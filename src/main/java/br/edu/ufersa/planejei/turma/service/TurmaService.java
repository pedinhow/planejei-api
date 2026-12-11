package br.edu.ufersa.planejei.turma.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.common.ClassificacaoCurricular;
import br.edu.ufersa.planejei.common.exception.AcessoNegadoException;
import br.edu.ufersa.planejei.common.exception.ConfirmacaoExclusaoNecessariaException;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.ParametroInvalidoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.common.web.dto.ResumoExclusao;
import br.edu.ufersa.planejei.disciplina.service.DisciplinaService;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.repository.EscolaRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.ExclusaoCascataService;
import br.edu.ufersa.planejei.turma.dto.TurmaMapper;
import br.edu.ufersa.planejei.turma.dto.TurmaResponse;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.repository.TurmaRepository;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regras de turma.
 *
 * <p>A turma pertence à escola, e a escola pertence a um único professor. O
 * professor só enxerga e altera turmas de escolas que lhe pertencem (RF005).
 * Turmas arquivadas não recebem planos, e turmas de escolas arquivadas ficam
 * fora das listagens ativas sem que seu campo individual seja alterado.</p>
 */
@Service
public class TurmaService {

	private final TurmaRepository turmaRepository;
	private final EscolaRepository escolaRepository;
	private final PlanoDeAulaRepository planoDeAulaRepository;
	private final ExclusaoCascataService exclusaoCascataService;
	private final LogAuditoriaService logAuditoriaService;
	private final DisciplinaService disciplinaService;

	public TurmaService(TurmaRepository turmaRepository,
			EscolaRepository escolaRepository,
			PlanoDeAulaRepository planoDeAulaRepository,
			ExclusaoCascataService exclusaoCascataService,
			LogAuditoriaService logAuditoriaService,
			DisciplinaService disciplinaService) {
		this.turmaRepository = turmaRepository;
		this.escolaRepository = escolaRepository;
		this.planoDeAulaRepository = planoDeAulaRepository;
		this.exclusaoCascataService = exclusaoCascataService;
		this.logAuditoriaService = logAuditoriaService;
		this.disciplinaService = disciplinaService;
	}

	@Transactional(readOnly = true)
	public List<Turma> listarDoUsuario(UUID usuarioId) {
		return turmaRepository.findByUsuarioId(usuarioId);
	}

	@Transactional(readOnly = true)
	public List<Turma> listarArquivadas(UUID usuarioId) {
		return turmaRepository.findArquivadasByUsuarioId(usuarioId);
	}

	@Transactional(readOnly = true)
	public List<Turma> listar(UUID usuarioId, String estado) {
		return switch (estado.toLowerCase()) {
			case "ativos", "ativas" -> listarDoUsuario(usuarioId);
			case "arquivados", "arquivadas" -> listarArquivadas(usuarioId);
			default -> throw new ParametroInvalidoException(
					"Estado inválido: " + estado + ". Use 'ativos' ou 'arquivados'");
		};
	}

	@Transactional(readOnly = true)
	public List<Turma> listarPorEscola(UUID escolaId, UUID usuarioId) {
		validarVinculo(escolaId, usuarioId);
		return turmaRepository.findByEscolaIdOrderByNomeAsc(escolaId);
	}

	@Transactional(readOnly = true)
	public Turma buscar(UUID turmaId, UUID usuarioId) {
		Turma turma = turmaRepository.findById(turmaId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada"));
		validarVinculo(turma.getEscola().getId(), usuarioId);
		return turma;
	}

	@Transactional(readOnly = true)
	public List<TurmaResponse> listarRespostasDoUsuario(UUID usuarioId) {
		return listarDoUsuario(usuarioId).stream().map(TurmaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<TurmaResponse> listarRespostas(UUID usuarioId, String estado) {
		return listar(usuarioId, estado).stream().map(TurmaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<TurmaResponse> listarRespostasArquivadas(UUID usuarioId) {
		return listarArquivadas(usuarioId).stream().map(TurmaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<TurmaResponse> listarRespostasPorEscola(UUID escolaId, UUID usuarioId) {
		return listarPorEscola(escolaId, usuarioId).stream().map(TurmaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public TurmaResponse buscarResposta(UUID turmaId, UUID usuarioId) {
		return TurmaMapper.toResponse(buscar(turmaId, usuarioId));
	}

	@Transactional
	public Turma criar(DadosTurmaCommand comando, UUID usuarioId) {
		exigirTexto(comando.nome(), "nome");
		exigirTexto(comando.anoSerie(), "anoSerie");
		if (comando.escolaId() == null) {
			throw new RegraDeNegocioException("O campo 'escolaId' é obrigatório");
		}
		Escola escola = validarVinculo(comando.escolaId(), usuarioId);
		if (escola.isArquivado()) {
			throw new ConflitoException("Escola arquivada não pode receber novas turmas");
		}

		Turma turma = new Turma();
		turma.setNome(comando.nome().trim());
		turma.setAnoSerie(comando.anoSerie().trim());
		aplicarClassificacao(turma, comando);
		turma.setEscola(escola);
		turma.setDisciplinas(disciplinaService.buscarPorIds(comando.disciplinaIds()));
		return turmaRepository.save(turma);
	}

	@Transactional
	public Turma atualizar(UUID turmaId, DadosTurmaCommand comando, UUID usuarioId) {
		exigirTexto(comando.nome(), "nome");
		exigirTexto(comando.anoSerie(), "anoSerie");
		if (comando.escolaId() == null) {
			throw new RegraDeNegocioException("O campo 'escolaId' é obrigatório");
		}

		Turma turma = buscar(turmaId, usuarioId);
		Escola escola = validarVinculo(comando.escolaId(), usuarioId);
		if (escola.isArquivado()) {
			throw new ConflitoException("Escola arquivada não pode receber novas turmas");
		}

		// C1: a escola do plano é derivada da turma. Transferir a turma preserva
		// os planos e seus vínculos; eles passam a constar da escola atual.
		turma.setNome(comando.nome().trim());
		turma.setAnoSerie(comando.anoSerie().trim());
		aplicarClassificacao(turma, comando);
		turma.setEscola(escola);
		if (comando.disciplinaIds() != null) {
			turma.setDisciplinas(disciplinaService.buscarPorIds(comando.disciplinaIds()));
		}
		return turma;
	}

	@Transactional
	public Turma arquivar(UUID turmaId, UUID usuarioId) {
		Turma turma = buscar(turmaId, usuarioId);
		turma.setArquivado(true);
		logAuditoriaService.registrar(usuarioId, "ARQUIVAR", "Turma", turmaId,
				Map.of("nome", turma.getNome()));
		return turma;
	}

	@Transactional
	public Turma desarquivar(UUID turmaId, UUID usuarioId) {
		Turma turma = buscar(turmaId, usuarioId);
		if (turma.getEscola().isArquivado()) {
			throw new ConflitoException(
					"Não é possível desarquivar uma turma de uma escola arquivada");
		}
		turma.setArquivado(false);
		logAuditoriaService.registrar(usuarioId, "DESARQUIVAR", "Turma", turmaId,
				Map.of("nome", turma.getNome()));
		return turma;
	}

	@Transactional(readOnly = true)
	public ResumoExclusao resumoExclusao(UUID turmaId, UUID usuarioId) {
		buscar(turmaId, usuarioId);
		return exclusaoCascataService.resumoDaTurma(turmaId, usuarioId);
	}

	/**
	 * Compatibilidade com chamadas internas e testes sem confirmação.
	 */
	@Transactional
	public void remover(UUID turmaId, UUID usuarioId) {
		Turma turma = buscar(turmaId, usuarioId);
		if (planoDeAulaRepository.existsByTurmaId(turmaId)) {
			throw new ConflitoException("A turma possui planos de aula e não pode ser removida");
		}
		exclusaoCascataService.agendarRemocaoDosArquivosDaTurma(turmaId, usuarioId);
		turmaRepository.delete(turma);
	}

	@Transactional
	public void remover(UUID turmaId, UUID usuarioId, boolean confirmado) {
		Turma turma = buscar(turmaId, usuarioId);
		ResumoExclusao resumo = exclusaoCascataService.resumoDaTurma(turmaId, usuarioId);

		if (resumo.temDependentes()) {
			throw new ConflitoException(
					"A turma possui " + resumo.planos() + " plano(s) e "
							+ resumo.materiais() + " material(is), inclusive arquivados. "
							+ "Trate os planos individualmente antes de excluir a turma.");
		}

		exclusaoCascataService.agendarRemocaoDosArquivosDaTurma(turmaId, usuarioId);
		turmaRepository.delete(turma);
		logAuditoriaService.registrar(usuarioId, "REMOVER", "Turma", turmaId,
				Map.of("nome", turma.getNome()));
	}

	private Escola validarVinculo(UUID escolaId, UUID usuarioId) {
		Escola escola = escolaRepository.findById(escolaId)
				.orElseThrow(() -> new AcessoNegadoException(
						"Professor não tem vínculo com a escola"));
		if (!escola.getUsuario().getId().equals(usuarioId)) {
			throw new AcessoNegadoException("Professor não tem vínculo com a escola");
		}
		return escola;
	}

	/**
	 * V19: {@code etapa} e {@code ano} são opcionais na API e derivados de
	 * {@code anoSerie} quando ausentes. Rótulos não reconhecidos (EJA,
	 * Multisseriada) ficam nulos e não participam da validação do plano.
	 */
	private void aplicarClassificacao(Turma turma, DadosTurmaCommand comando) {
		String etapa = comando.etapa() == null || comando.etapa().isBlank()
				? ClassificacaoCurricular.etapaDeAnoSerie(comando.anoSerie())
				: comando.etapa().trim();
		Integer ano = comando.ano();
		if (ClassificacaoCurricular.EDUCACAO_INFANTIL.equals(etapa) && ano != null) {
			throw new RegraDeNegocioException(
					"Educação Infantil não possui ano escolar");
		}
		if (ano == null && !ClassificacaoCurricular.EDUCACAO_INFANTIL.equals(etapa)
				&& !ClassificacaoCurricular.ENSINO_MEDIO.equals(etapa)) {
			ano = ClassificacaoCurricular.anoDeAnoSerie(comando.anoSerie());
		}
		if (ano != null && (ano < 1 || ano > 9)) {
			throw new RegraDeNegocioException("O campo 'ano' deve estar entre 1 e 9");
		}
		turma.setEtapa(etapa);
		turma.setAno(ano);
	}

	private static void exigirTexto(String valor, String campo) {
		if (valor == null || valor.isBlank()) {
			throw new RegraDeNegocioException("O campo '" + campo + "' é obrigatório");
		}
	}

}
