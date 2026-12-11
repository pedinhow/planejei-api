package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.service.HabilidadeService;
import br.edu.ufersa.planejei.bncc.service.ObjetoConhecimentoService;
import br.edu.ufersa.planejei.common.ClassificacaoCurricular;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.disciplina.service.DisciplinaService;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.dto.PlanoMapper;
import br.edu.ufersa.planejei.plano.dto.PlanoResumoResponse;
import br.edu.ufersa.planejei.plano.dto.PlanoResponse;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaSpecifications;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.plano.service.command.FiltroPlanoCommand;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Regras do plano de aula.
 *
 * <p>O plano pertence ao professor. A turma precisa ser de uma escola em que
 * ele tem vínculo; o bimestre, se informado, precisa ser dele. Quando o
 * bimestre não é informado, o serviço procura o vigente pela data de execução
 * (RF007).</p>
 *
 * <p>Objetos de conhecimento do tipo {@code DISCIPLINA} precisam pertencer à
 * disciplina do plano. Objetos e habilidades de Computação são transversais e
 * não têm disciplina, mas continuam vinculados a uma etapa (V19). Etapa e ano
 * são comparados com a turma apenas quando reconhecidos nos dois lados; turmas
 * com {@code etapa}/{@code ano} nulos mantêm o comportamento anterior.</p>
 */
@Service
public class PlanoDeAulaService {

	private final PlanoDeAulaRepository planoDeAulaRepository;
	private final TurmaService turmaService;
	private final DisciplinaService disciplinaService;
	private final BimestreService bimestreService;
	private final ObjetoConhecimentoService objetoConhecimentoService;
	private final HabilidadeService habilidadeService;
	private final UsuarioRepository usuarioRepository;
	private final LogAuditoriaService logAuditoriaService;
	private final ExclusaoCascataService exclusaoCascataService;

	public PlanoDeAulaService(PlanoDeAulaRepository planoDeAulaRepository,
			TurmaService turmaService,
			DisciplinaService disciplinaService,
			BimestreService bimestreService,
			ObjetoConhecimentoService objetoConhecimentoService,
			HabilidadeService habilidadeService,
			UsuarioRepository usuarioRepository,
			LogAuditoriaService logAuditoriaService,
			ExclusaoCascataService exclusaoCascataService) {
		this.planoDeAulaRepository = planoDeAulaRepository;
		this.turmaService = turmaService;
		this.disciplinaService = disciplinaService;
		this.bimestreService = bimestreService;
		this.objetoConhecimentoService = objetoConhecimentoService;
		this.habilidadeService = habilidadeService;
		this.usuarioRepository = usuarioRepository;
		this.logAuditoriaService = logAuditoriaService;
		this.exclusaoCascataService = exclusaoCascataService;
	}

	@Transactional(readOnly = true)
	public PlanoDeAula buscar(UUID id, UUID usuarioId) {
		return planoDeAulaRepository.findByIdAndUsuarioId(id, usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Plano de aula não encontrado"));
	}

	@Transactional(readOnly = true)
	public Page<PlanoDeAula> listar(FiltroPlanoCommand filtro, Pageable pageable, UUID usuarioId) {
		FiltroPlanoCommand f = filtro == null
				? new FiltroPlanoCommand(null, null, null, null, null, null, null)
				: filtro;

		Specification<PlanoDeAula> spec = PlanoDeAulaSpecifications.doUsuario(usuarioId)
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(f.dataInicio(), f.dataFim()))
				.and(PlanoDeAulaSpecifications.daTurma(f.turmaId()))
				.and(PlanoDeAulaSpecifications.daEscola(f.escolaId()))
				.and(PlanoDeAulaSpecifications.doBimestre(f.bimestreId()))
				.and(f.status() == null
						? PlanoDeAulaSpecifications.ativos()
						: PlanoDeAulaSpecifications.comStatus(f.status()))
				.and(PlanoDeAulaSpecifications.comBusca(f.busca()));

		return planoDeAulaRepository.findAll(spec, pageable);
	}

	@Transactional(readOnly = true)
	public Page<PlanoResumoResponse> listarRespostas(FiltroPlanoCommand filtro,
			Pageable pageable, UUID usuarioId) {
		return listar(filtro, pageable, usuarioId).map(PlanoMapper::toResumo);
	}

	@Transactional(readOnly = true)
	public PlanoResponse buscarResposta(UUID id, UUID usuarioId) {
		return PlanoMapper.toResponse(buscar(id, usuarioId));
	}

	@Transactional
	public PlanoDeAula criar(DadosPlanoCommand comando, UUID usuarioId) {
		validar(comando);
		// Serializa com criar/alterar/arquivar bimestre: a associação do plano
		// depende do período e do estado de arquivamento (RF007/RF009).
		bimestreService.travarEscritaDoProfessor(usuarioId);
		Turma turma = turmaService.buscar(comando.turmaId(), usuarioId);
		if (turma.isArquivado() || turma.getEscola().isArquivado()) {
			throw new ConflitoException("Turma arquivada não pode receber novos planos");
		}
		Disciplina disciplina = disciplinaService.buscar(comando.disciplinaId());
		Bimestre bimestre = resolverBimestre(usuarioId, comando.dataExecucao(), comando.bimestreId());
		Set<ObjetoConhecimento> objetos = objetoConhecimentoService
				.buscarPorIds(comando.objetosConhecimentoIds());
		Set<Habilidade> habilidades = habilidadeService.buscarPorIds(comando.habilidadesIds());
		validarBncc(disciplina, turma, objetos, habilidades);

		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));

		PlanoDeAula plano = new PlanoDeAula();
		plano.setUsuario(usuario);
		plano.setStatus(comando.status() == null
				? StatusPlanoDeAula.RASCUNHO
				: comando.status());
		if (plano.getStatus() == StatusPlanoDeAula.ARQUIVADO) {
			throw new RegraDeNegocioException(
					"Use a operação de arquivar para criar um plano arquivado");
		}

		aplicar(plano, comando, turma, disciplina, bimestre, objetos, habilidades);
		planoDeAulaRepository.save(plano);

		logAuditoriaService.registrar(usuarioId, "CRIAR", "PlanoDeAula", plano.getId(),
				Map.of("titulo", plano.getTitulo()));
		return plano;
	}

	@Transactional
	public PlanoDeAula atualizar(UUID id, DadosPlanoCommand comando, UUID usuarioId) {
		// Adquirir antes de ler o plano evita que o arquivamento do bimestre
		// (ou do plano) aconteça entre a leitura e a escrita.
		bimestreService.travarEscritaDoProfessor(usuarioId);
		PlanoDeAula plano = buscar(id, usuarioId);
		if (plano.getStatus() == StatusPlanoDeAula.ARQUIVADO) {
			throw new ConflitoException("Plano arquivado não pode ser alterado");
		}
		validarUnidadeNaoArquivada(plano.getTurma());
		validar(comando);

		Turma turma = turmaService.buscar(comando.turmaId(), usuarioId);
		// A validação da criação também vale ao mover o plano para outra turma.
		validarUnidadeNaoArquivada(turma);
		Disciplina disciplina = disciplinaService.buscar(comando.disciplinaId());
		Bimestre bimestre = resolverBimestre(usuarioId, comando.dataExecucao(), comando.bimestreId());
		Set<ObjetoConhecimento> objetos = objetoConhecimentoService
				.buscarPorIds(comando.objetosConhecimentoIds());
		Set<Habilidade> habilidades = habilidadeService.buscarPorIds(comando.habilidadesIds());
		validarBncc(disciplina, turma, objetos, habilidades);

		if (comando.status() != null) {
			if (comando.status() == StatusPlanoDeAula.ARQUIVADO) {
				throw new RegraDeNegocioException(
						"Use a operação de arquivar para arquivar o plano");
			}
			plano.setStatus(comando.status());
		}

		aplicar(plano, comando, turma, disciplina, bimestre, objetos, habilidades);

		logAuditoriaService.registrar(usuarioId, "ATUALIZAR", "PlanoDeAula", plano.getId(),
				Map.of("titulo", plano.getTitulo()));
		return plano;
	}

	@Transactional
	public PlanoDeAula arquivar(UUID id, UUID usuarioId) {
		// Mesmo lock de criar/atualizar: evita que uma edição concorrente
		// sobrescreva o arquivamento (e vice-versa).
		bimestreService.travarEscritaDoProfessor(usuarioId);
		PlanoDeAula plano = buscar(id, usuarioId);
		if (plano.getStatus() == StatusPlanoDeAula.ARQUIVADO) {
			return plano;
		}
		plano.setStatus(StatusPlanoDeAula.ARQUIVADO);
		logAuditoriaService.registrar(usuarioId, "ARQUIVAR", "PlanoDeAula", plano.getId(),
				Map.of("titulo", plano.getTitulo()));
		return plano;
	}

	/** Exclusão permanente e individual de um plano, em qualquer situação. */
	@Transactional
	public void remover(UUID id, UUID usuarioId) {
		bimestreService.travarEscritaDoProfessor(usuarioId);
		PlanoDeAula plano = buscar(id, usuarioId);
		exclusaoCascataService.agendarRemocaoDosArquivosDoPlano(id, usuarioId);
		planoDeAulaRepository.delete(plano);
		logAuditoriaService.registrar(usuarioId, "REMOVER", "PlanoDeAula", id,
				Map.of("titulo", plano.getTitulo(), "status", plano.getStatus().name()));
	}

	private Bimestre resolverBimestre(UUID usuarioId, LocalDate data, UUID bimestreId) {
		if (bimestreId != null) {
			Bimestre bimestre = bimestreService.buscar(bimestreId, usuarioId);
			if (bimestre.isArquivado()) {
				throw new ConflitoException(
						"Bimestre arquivado não pode receber planos");
			}
			if (data.isBefore(bimestre.getDataInicio())
					|| data.isAfter(bimestre.getDataFim())) {
				throw new RegraDeNegocioException(
						"A data de execução não pertence ao bimestre informado");
			}
			return bimestre;
		}
		Optional<Bimestre> vigente = bimestreService.resolverVigente(usuarioId, data);
		if (vigente.isEmpty() && bimestreService.existeArquivadoVigente(usuarioId, data)) {
			throw new ConflitoException(
					"Bimestre arquivado não pode receber planos");
		}
		return vigente.orElse(null);
	}

	private void validar(DadosPlanoCommand comando) {
		if (comando.titulo() == null || comando.titulo().isBlank()) {
			throw new RegraDeNegocioException("O campo 'titulo' é obrigatório");
		}
		if (comando.dataExecucao() == null) {
			throw new RegraDeNegocioException("O campo 'dataExecucao' é obrigatório");
		}
		if (comando.turmaId() == null) {
			throw new RegraDeNegocioException("O campo 'turmaId' é obrigatório");
		}
		if (comando.disciplinaId() == null) {
			throw new RegraDeNegocioException("O campo 'disciplinaId' é obrigatório");
		}
		if (comando.duracaoHorasAula() != null && comando.duracaoHorasAula() <= 0) {
			throw new RegraDeNegocioException(
					"A duração em horas-aula deve ser maior que zero");
		}
		validarSemNulos(comando.objetosConhecimentoIds(), "objetosConhecimentoIds");
		validarSemNulos(comando.habilidadesIds(), "habilidadesIds");
	}

	/**
	 * {@code findAllById} lança {@link IllegalArgumentException} quando a
	 * coleção contém {@code null}. Validar aqui transforma o erro em 400 antes
	 * de chegar ao repositório.
	 */
	private static void validarSemNulos(Collection<UUID> ids, String campo) {
		// Não usar contains(null): coleções imutáveis (Set.of, List.of) lançam
		// NullPointerException nessa chamada.
		if (ids != null && ids.stream().anyMatch(id -> id == null)) {
			throw new RegraDeNegocioException(
					"O campo '" + campo + "' não pode conter valores nulos");
		}
	}

	/**
	 * Arquivar turma ou escola retira as turmas das listagens ativas e preserva
	 * os planos. Por isso a escrita nesses planos deve ser bloqueada — mas a
	 * consulta e o download continuam permitidos.
	 */
	private void validarUnidadeNaoArquivada(Turma turma) {
		if (turma != null && (turma.isArquivado()
				|| (turma.getEscola() != null && turma.getEscola().isArquivado()))) {
			throw new ConflitoException(
					"Turma ou escola arquivada não permite alterar o plano");
		}
	}

	/**
	 * Ponto único de validação curricular (criação e atualização de plano).
	 *
	 * <p>Ordem: disciplina, etapa e ano. A disciplina é inferida para
	 * habilidades pelos objetos associados; Computação não exige disciplina,
	 * mas sua etapa é respeitada. Etapas/anos não reconhecidos são ignorados
	 * por decisão de compatibilidade com dados históricos.</p>
	 */
	private void validarBncc(Disciplina disciplina, Turma turma,
			Set<ObjetoConhecimento> objetos, Set<Habilidade> habilidades) {
		String etapaTurma = turma == null ? null : turma.getEtapa();
		Integer anoTurma = turma == null ? null : turma.getAno();

		for (ObjetoConhecimento objeto : objetos) {
			if (objeto.getTipo() == TipoObjetoConhecimento.DISCIPLINA
					&& (objeto.getDisciplina() == null
							|| !objeto.getDisciplina().getId().equals(disciplina.getId()))) {
				throw new RegraDeNegocioException(
						"Objeto de conhecimento não pertence à disciplina do plano: "
								+ objeto.getNome());
			}
			if (!ClassificacaoCurricular.etapaCompativel(etapaTurma, objeto.getEtapa())) {
				throw new RegraDeNegocioException(
						"Objeto de conhecimento de etapa incompatível com a turma: "
								+ objeto.getNome() + " (" + objeto.getEtapa() + ")");
			}
		}

		for (Habilidade habilidade : habilidades) {
			if (habilidade.getTipo() == TipoObjetoConhecimento.DISCIPLINA
					&& !habilidade.getObjetos().isEmpty()) {
				boolean pertence = habilidade.getObjetos().stream()
						.anyMatch(objeto -> objeto.getTipo() == TipoObjetoConhecimento.DISCIPLINA
								&& objeto.getDisciplina() != null
								&& objeto.getDisciplina().getId().equals(disciplina.getId()));
				if (!pertence) {
					throw new RegraDeNegocioException(
							"Habilidade não pertence à disciplina do plano: "
									+ habilidade.getCodigo());
				}
			}
			if (!ClassificacaoCurricular.etapaCompativel(etapaTurma, habilidade.getEtapa())) {
				throw new RegraDeNegocioException(
						"Habilidade de etapa incompatível com a turma: "
								+ habilidade.getCodigo() + " (" + habilidade.getEtapa() + ")");
			}
			if (!ClassificacaoCurricular.anoCompativel(anoTurma, habilidade.getAnoInicial(),
					habilidade.getAnoFinal())) {
				throw new RegraDeNegocioException(
						"Habilidade de ano incompatível com a turma: "
								+ habilidade.getCodigo() + " ("
								+ habilidade.getAnoInicial() + "-" + habilidade.getAnoFinal() + ")");
			}
		}
	}

	private void aplicar(PlanoDeAula plano, DadosPlanoCommand comando, Turma turma,
			Disciplina disciplina, Bimestre bimestre, Set<ObjetoConhecimento> objetos,
			Set<Habilidade> habilidades) {
		plano.setTitulo(comando.titulo().trim());
		plano.setObjetivo(comando.objetivo());
		plano.setMetodologia(comando.metodologia());
		plano.setRecursosTecnologicos(comando.recursosTecnologicos());
		plano.setMateriaisDidaticos(comando.materiaisDidaticos());
		plano.setReferencias(comando.referencias());
		plano.setDataExecucao(comando.dataExecucao());
		plano.setDuracaoHorasAula(comando.duracaoHorasAula());
		plano.setTurma(turma);
		plano.setDisciplina(disciplina);
		plano.setBimestre(bimestre);
		plano.getObjetosConhecimento().clear();
		plano.getObjetosConhecimento().addAll(objetos);
		plano.getHabilidades().clear();
		plano.getHabilidades().addAll(habilidades);
	}

}
