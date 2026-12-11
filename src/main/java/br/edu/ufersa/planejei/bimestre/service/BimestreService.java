package br.edu.ufersa.planejei.bimestre.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.bimestre.dto.BimestreMapper;
import br.edu.ufersa.planejei.bimestre.dto.BimestreResponse;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.repository.BimestreRepository;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Regras de bimestre.
 *
 * <p>Dois bimestres do mesmo professor não podem se sobrepor: sem isso, a
 * associação automática do plano pela data ficaria ambígua (RF007).</p>
 *
 * <p>Arquivar um bimestre arquiva os planos vinculados (RF009). Ao alterar as
 * datas, os planos sem bimestre ou vinculados a este são reavaliados pela data
 * de execução.</p>
 */
@Service
public class BimestreService {

	private final BimestreRepository bimestreRepository;
	private final PlanoDeAulaRepository planoDeAulaRepository;
	private final UsuarioRepository usuarioRepository;
	private final LogAuditoriaService logAuditoriaService;

	public BimestreService(BimestreRepository bimestreRepository,
			PlanoDeAulaRepository planoDeAulaRepository,
			UsuarioRepository usuarioRepository,
			LogAuditoriaService logAuditoriaService) {
		this.bimestreRepository = bimestreRepository;
		this.planoDeAulaRepository = planoDeAulaRepository;
		this.usuarioRepository = usuarioRepository;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional(readOnly = true)
	public Page<Bimestre> listar(UUID usuarioId, Pageable pageable) {
		return bimestreRepository.findByUsuarioId(usuarioId, pageable);
	}

	@Transactional(readOnly = true)
	public Bimestre buscar(UUID id, UUID usuarioId) {
		return bimestreRepository.findByIdAndUsuarioId(id, usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Bimestre não encontrado"));
	}

	@Transactional(readOnly = true)
	public Page<BimestreResponse> listarRespostas(UUID usuarioId, Pageable pageable) {
		return listar(usuarioId, pageable).map(BimestreMapper::toResponse);
	}

	@Transactional(readOnly = true)
	public BimestreResponse buscarResposta(UUID id, UUID usuarioId) {
		return BimestreMapper.toResponse(buscar(id, usuarioId));
	}

	@Transactional
	public Bimestre criar(DadosBimestreCommand comando, UUID usuarioId) {
		validarDados(comando);
		bimestreRepository.travarPorUsuario(usuarioId);
		validarSobreposicao(usuarioId, comando.dataInicio(), comando.dataFim(), null);

		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));

		Bimestre bimestre = new Bimestre();
		bimestre.setNome(comando.nome().trim());
		bimestre.setDataInicio(comando.dataInicio());
		bimestre.setDataFim(comando.dataFim());
		bimestre.setUsuario(usuario);
		bimestreRepository.save(bimestre);

		// Planos já existentes com data dentro do novo período passam a
		// integrá-lo (mesma lógica do RF007 ao alterar as datas).
		reavaliarPlanos(usuarioId, bimestre);

		logAuditoriaService.registrar(usuarioId, "CRIAR", "Bimestre", bimestre.getId(),
				Map.of("nome", bimestre.getNome()));
		return bimestre;
	}

	@Transactional
	public Bimestre atualizar(UUID id, DadosBimestreCommand comando, UUID usuarioId) {
		validarDados(comando);
		Bimestre bimestre = buscar(id, usuarioId);
		if (bimestre.isArquivado()) {
			throw new ConflitoException("Bimestre arquivado não pode ser alterado");
		}
		bimestreRepository.travarPorUsuario(usuarioId);
		validarSobreposicao(usuarioId, comando.dataInicio(), comando.dataFim(), id);

		bimestre.setNome(comando.nome().trim());
		bimestre.setDataInicio(comando.dataInicio());
		bimestre.setDataFim(comando.dataFim());

		reavaliarPlanos(usuarioId, bimestre);

		logAuditoriaService.registrar(usuarioId, "ATUALIZAR", "Bimestre", bimestre.getId(),
				Map.of("nome", bimestre.getNome()));
		return bimestre;
	}

	@Transactional
	public Bimestre arquivar(UUID id, UUID usuarioId) {
		bimestreRepository.travarPorUsuario(usuarioId);
		Bimestre bimestre = buscar(id, usuarioId);
		if (bimestre.isArquivado()) {
			return bimestre;
		}

		bimestre.setArquivado(true);
		for (PlanoDeAula plano : planoDeAulaRepository.findParaArquivar(
				usuarioId, id, bimestre.getDataInicio(), bimestre.getDataFim())) {
			plano.setStatus(StatusPlanoDeAula.ARQUIVADO);
		}

		logAuditoriaService.registrar(usuarioId, "ARQUIVAR", "Bimestre", bimestre.getId(),
				Map.of("nome", bimestre.getNome()));
		return bimestre;
	}

	/**
	 * Reabre um bimestre arquivado (C2).
	 *
	 * <p>Apenas o estado do bimestre é alterado: datas, planos, vínculos e o
	 * status dos planos já arquivados são preservados. Depois da reabertura o
	 * período volta a ser considerado vigente pela resolução automática de
	 * planos e pode ser arquivado novamente.</p>
	 */
	@Transactional
	public Bimestre desarquivar(UUID id, UUID usuarioId) {
		bimestreRepository.travarPorUsuario(usuarioId);
		Bimestre bimestre = buscar(id, usuarioId);
		if (!bimestre.isArquivado()) {
			return bimestre;
		}

		bimestre.setArquivado(false);
		logAuditoriaService.registrar(usuarioId, "DESARQUIVAR", "Bimestre", bimestre.getId(),
				Map.of("nome", bimestre.getNome()));
		return bimestre;
	}

	/**
	 * Procura o bimestre não arquivado do professor que contém a data.
	 *
	 * @return vazio quando a data está fora de todos os bimestres
	 * @throws RegraDeNegocioException se houver mais de um (dados legados)
	 */
	@Transactional(readOnly = true)
	public Optional<Bimestre> resolverVigente(UUID usuarioId, LocalDate data) {
		if (data == null) {
			throw new RegraDeNegocioException("A data de execução é obrigatória");
		}
		List<Bimestre> vigentes = bimestreRepository.buscarVigentes(usuarioId, data).stream()
				.filter(bimestre -> !bimestre.isArquivado())
				.toList();
		return escolherVigente(vigentes, data);
	}

	private static Optional<Bimestre> escolherVigente(List<Bimestre> vigentes, LocalDate data) {
		if (vigentes.size() > 1) {
			throw new ConflitoException(
					"Há mais de um bimestre vigente para a data " + data);
		}
		return vigentes.stream().findFirst();
	}

	/**
	 * Indica se a data cai em um bimestre arquivado do professor.
	 *
	 * <p>Usado na criação/edição de plano: se não há bimestre vigente, mas há
	 * um período arquivado cobrindo a data, o plano não pode ser aceito. Sem
	 * essa checagem o plano seria gravado com {@code bimestre} nulo,
	 * contrariando o arquivamento em cascata do RF009.</p>
	 */
	@Transactional(readOnly = true)
	public boolean existeArquivadoVigente(UUID usuarioId, LocalDate data) {
		return bimestreRepository.buscarVigentes(usuarioId, data).stream()
				.anyMatch(Bimestre::isArquivado);
	}

	/**
	 * Adquire o mesmo lock consultivo usado nas escritas de bimestre.
	 *
	 * <p>Serve para quem escreve planos: a associação plano–bimestre depende
	 * do período e do estado de arquivamento. Sem o lock, um plano poderia ser
	 * criado entre a consulta e o arquivamento, escapando da cascata do RF009.
	 * O lock é de transação e é liberado no commit/rollback.</p>
	 */
	@Transactional
	public void travarEscritaDoProfessor(UUID usuarioId) {
		bimestreRepository.travarPorUsuario(usuarioId);
	}

	private void validarDados(DadosBimestreCommand comando) {
		if (comando.nome() == null || comando.nome().isBlank()) {
			throw new RegraDeNegocioException("O campo 'nome' é obrigatório");
		}
		if (comando.dataInicio() == null || comando.dataFim() == null) {
			throw new RegraDeNegocioException("As datas de início e fim são obrigatórias");
		}
		if (comando.dataFim().isBefore(comando.dataInicio())) {
			throw new RegraDeNegocioException(
					"A data final não pode ser anterior à data inicial");
		}
	}

	private void validarSobreposicao(UUID usuarioId, LocalDate inicio, LocalDate fim, UUID ignorarId) {
		if (bimestreRepository.existeSobreposicao(usuarioId, inicio, fim, ignorarId)) {
			throw new ConflitoException(
					"Já existe um bimestre do professor nesse intervalo");
		}
	}

	private void reavaliarPlanos(UUID usuarioId, Bimestre bimestreAtualizado) {
		// Carrega os bimestres uma vez; resolverVigente por plano faria uma
		// consulta por plano (N+1) em um laço que pode percorrer muitos planos.
		List<Bimestre> bimestres = bimestreRepository
				.findByUsuarioIdAndArquivadoFalseOrderByDataInicioDesc(usuarioId);
		for (PlanoDeAula plano : planoDeAulaRepository
				.findByUsuarioIdOrderByDataExecucaoDesc(usuarioId)) {
			if (plano.getStatus() == StatusPlanoDeAula.ARQUIVADO) {
				continue;
			}
			boolean semBimestre = plano.getBimestre() == null;
			boolean noBimestreAtualizado = plano.getBimestre() != null
					&& plano.getBimestre().getId().equals(bimestreAtualizado.getId());
			if (!semBimestre && !noBimestreAtualizado) {
				continue;
			}
			LocalDate data = plano.getDataExecucao();
			List<Bimestre> vigentes = bimestres.stream()
					.filter(bimestre -> !data.isBefore(bimestre.getDataInicio())
							&& !data.isAfter(bimestre.getDataFim()))
					.toList();
			plano.setBimestre(escolherVigente(vigentes, data).orElse(null));
		}
	}

}
