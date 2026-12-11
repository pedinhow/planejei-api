package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.dto.AtividadeMapper;
import br.edu.ufersa.planejei.plano.dto.AtividadeResponse;
import br.edu.ufersa.planejei.plano.repository.AtividadeRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;
import br.edu.ufersa.planejei.turma.entity.Turma;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regras das atividades do plano.
 *
 * <p>A atividade sempre pertence a um plano; o dono é o dono do plano. Plano
 * arquivado não aceita alteração.</p>
 */
@Service
public class AtividadeService {

	private final AtividadeRepository atividadeRepository;
	private final PlanoDeAulaRepository planoDeAulaRepository;
	private final CatalogoSugestoesService catalogoSugestoesService;
	private final LogAuditoriaService logAuditoriaService;

	public AtividadeService(AtividadeRepository atividadeRepository,
			PlanoDeAulaRepository planoDeAulaRepository,
			CatalogoSugestoesService catalogoSugestoesService,
			LogAuditoriaService logAuditoriaService) {
		this.atividadeRepository = atividadeRepository;
		this.planoDeAulaRepository = planoDeAulaRepository;
		this.catalogoSugestoesService = catalogoSugestoesService;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional(readOnly = true)
	public List<Atividade> listar(UUID planoId, UUID usuarioId) {
		garantirPlano(planoId, usuarioId);
		return atividadeRepository.findByPlanoDeAulaIdOrderByCriadoEmAsc(planoId);
	}

	@Transactional(readOnly = true)
	public List<AtividadeResponse> listarRespostas(UUID planoId, UUID usuarioId) {
		return listar(planoId, usuarioId).stream().map(AtividadeMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public AtividadeResponse buscarResposta(UUID atividadeId, UUID usuarioId) {
		return AtividadeMapper.toResponse(buscarDoUsuario(atividadeId, usuarioId));
	}

	@Transactional
	public Atividade adicionar(UUID planoId, DadosAtividadeCommand comando, UUID usuarioId) {
		PlanoDeAula plano = garantirPlano(planoId, usuarioId);
		validarPlanoEditavel(plano);
		validarComando(comando);

		Atividade atividade = new Atividade();
		aplicar(atividade, comando);
		atividade.setPlanoDeAula(plano);
		atividadeRepository.save(atividade);

		logAuditoriaService.registrar(usuarioId, "CRIAR", "Atividade", atividade.getId(),
				Map.of("planoDeAulaId", planoId.toString()));
		return atividade;
	}

	@Transactional
	public AtividadeResponse adicionarResposta(UUID planoId, DadosAtividadeCommand comando,
			UUID usuarioId) {
		return AtividadeMapper.toResponse(adicionar(planoId, comando, usuarioId));
	}

	@Transactional
	public Atividade atualizar(UUID atividadeId, DadosAtividadeCommand comando, UUID usuarioId) {
		Atividade atividade = buscarDoUsuario(atividadeId, usuarioId);
		validarPlanoEditavel(atividade.getPlanoDeAula());
		validarComando(comando);
		aplicar(atividade, comando);

		logAuditoriaService.registrar(usuarioId, "ATUALIZAR", "Atividade", atividade.getId(),
				Map.of("planoDeAulaId", atividade.getPlanoDeAula().getId().toString()));
		return atividade;
	}

	@Transactional
	public AtividadeResponse atualizarResposta(UUID atividadeId, DadosAtividadeCommand comando,
			UUID usuarioId) {
		return AtividadeMapper.toResponse(atualizar(atividadeId, comando, usuarioId));
	}

	@Transactional
	public void remover(UUID atividadeId, UUID usuarioId) {
		Atividade atividade = buscarDoUsuario(atividadeId, usuarioId);
		validarPlanoEditavel(atividade.getPlanoDeAula());
		atividadeRepository.delete(atividade);

		logAuditoriaService.registrar(usuarioId, "REMOVER", "Atividade", atividadeId,
				Map.of("planoDeAulaId", atividade.getPlanoDeAula().getId().toString()));
	}

	private PlanoDeAula garantirPlano(UUID planoId, UUID usuarioId) {
		return planoDeAulaRepository.findByIdAndUsuarioId(planoId, usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Plano de aula não encontrado"));
	}

	private Atividade buscarDoUsuario(UUID atividadeId, UUID usuarioId) {
		Atividade atividade = atividadeRepository.findById(atividadeId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada"));
		if (!atividade.getPlanoDeAula().getUsuario().getId().equals(usuarioId)) {
			throw new RecursoNaoEncontradoException("Atividade não encontrada");
		}
		return atividade;
	}

	private void validarPlanoEditavel(PlanoDeAula plano) {
		if (plano.getStatus() == StatusPlanoDeAula.ARQUIVADO) {
			throw new ConflitoException("Plano arquivado não pode ser alterado");
		}
		Turma turma = plano.getTurma();
		if (turma != null && (turma.isArquivado()
				|| (turma.getEscola() != null && turma.getEscola().isArquivado()))) {
			throw new ConflitoException(
					"Turma ou escola arquivada não permite alterar atividades");
		}
	}

	private void validarComando(DadosAtividadeCommand comando) {
		if (comando.descricao() == null || comando.descricao().isBlank()) {
			throw new RegraDeNegocioException("O campo 'descricao' é obrigatório");
		}
	}

	private void aplicar(Atividade atividade, DadosAtividadeCommand comando) {
		atividade.setDescricao(comando.descricao().trim());
		atividade.setAvaliativa(comando.avaliativa());

		// A origem é definida pelo backend. Se o cliente informa um id válido
		// do catálogo, a sugestão é copiada para a atividade do plano. Depois
		// disso, a atividade é independente: editá-la não altera o catálogo
		// nem outras atividades. Sem sugestaoId, é atividade personalizada.
		if (comando.sugestaoId() != null && !comando.sugestaoId().isBlank()) {
			var sugestao = catalogoSugestoesService.buscar(comando.sugestaoId());
			atividade.setDescricao(sugestao.descricao());
			atividade.setSugerida(true);
		} else {
			atividade.setSugerida(false);
		}
	}

}
