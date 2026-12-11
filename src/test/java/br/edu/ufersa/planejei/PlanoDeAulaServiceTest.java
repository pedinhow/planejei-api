package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.common.exception.AcessoNegadoException;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.plano.service.command.FiltroPlanoCommand;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regras do plano de aula: isolamento por dono, vínculo com a escola,
 * bimestre automático (RF007), coerência da BNCC e arquivamento.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlanoDeAulaServiceTest {

	private static final LocalDate DATA_DENTRO_DO_BIMESTRE = LocalDate.of(2026, 3, 10);

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private BimestreService bimestreService;

	@Autowired
	private PlanoDeAulaService planoDeAulaService;

	@Autowired
	private LogAuditoriaRepository logAuditoriaRepository;

	@Autowired
	private DataSource dataSource;

	private Usuario professor;
	private Usuario outroProfessor;
	private Escola escola;
	private Turma turma;
	private Disciplina disciplina;
	private Bimestre bimestre;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();

		escola = DadosTeste.escola(entityManager, professor);
		turma = DadosTeste.turma(entityManager, escola);
		disciplina = DadosTeste.portugues(entityManager);
		bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());
	}

	@Test
	void criarAssociaBimestreAutomaticamentePelaData() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		assertThat(plano.getBimestre()).isNotNull();
		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());
		assertThat(plano.getStatus()).isEqualTo(StatusPlanoDeAula.RASCUNHO);

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("PlanoDeAula", plano.getId()))
				.extracting(LogAuditoria::getDetalhes)
				.containsExactly("{\"titulo\":\"Aula de teste\"}");
	}

	@Test
	void criarForaDeBimestreFicaSemBimestre() {
		PlanoDeAula plano = criar(comando(LocalDate.of(2026, 6, 1), null));

		assertThat(plano.getBimestre()).isNull();
	}

	@Test
	void criarComBimestreExplicitoRespeitaEscolha() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, bimestre.getId()));

		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());
	}

	@Test
	void criarComBimestreExplicitoForaDoPeriodoERejeitado() {
		assertThatThrownBy(() -> criar(comando(LocalDate.of(2026, 6, 1), bimestre.getId())))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("não pertence ao bimestre");
	}

	@Test
	void criarComBimestreArquivadoERejeitado() {
		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThatThrownBy(() -> criar(comando(DATA_DENTRO_DO_BIMESTRE, bimestre.getId())))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("arquivado");
	}

	@Test
	void criarSemBimestreExplicitoEmPeriodoArquivadoERejeitado() {
		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThatThrownBy(() -> criar(comando(DATA_DENTRO_DO_BIMESTRE, null)))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivado");
	}

	@Test
	void criarPlanoAposDesarquivarBimestre() {
		bimestreService.arquivar(bimestre.getId(), professor.getId());
		bimestreService.desarquivar(bimestre.getId(), professor.getId());

		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		assertThat(plano.getBimestre()).isNotNull();
		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());
	}

	@Test
	void editarPlanoCriadoAposDesarquivarBimestre() {
		bimestreService.arquivar(bimestre.getId(), professor.getId());
		bimestreService.desarquivar(bimestre.getId(), professor.getId());
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		PlanoDeAula atualizado = planoDeAulaService.atualizar(
				plano.getId(), comando(DATA_DENTRO_DO_BIMESTRE, null), professor.getId());

		assertThat(atualizado.getStatus()).isEqualTo(StatusPlanoDeAula.RASCUNHO);
		assertThat(atualizado.getBimestre().getId()).isEqualTo(bimestre.getId());
	}

	@Test
	void planoArquivadoPeloBimestreContinuaNaoEditavelAposDesarquivar() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));
		bimestreService.arquivar(bimestre.getId(), professor.getId());
		bimestreService.desarquivar(bimestre.getId(), professor.getId());

		assertThat(plano.getStatus()).isEqualTo(StatusPlanoDeAula.ARQUIVADO);
		assertThatThrownBy(() -> planoDeAulaService.atualizar(
				plano.getId(), comando(DATA_DENTRO_DO_BIMESTRE, null), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivado");
	}

	@Test
	void criarComTurmaDeEscolaSemVinculoENegado() {
		DadosPlanoCommand comando = comando(DATA_DENTRO_DO_BIMESTRE, null);

		assertThatThrownBy(() -> planoDeAulaService.criar(comando, outroProfessor.getId()))
				.isInstanceOf(AcessoNegadoException.class)
				.hasMessageContaining("vínculo");
	}

	@Test
	void criarComBimestreDeOutroProfessorERejeitado() {
		Bimestre doOutro = bimestreService.criar(new DadosBimestreCommand(
				"Bimestre do outro", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				outroProfessor.getId());

		assertThatThrownBy(() -> criar(comando(DATA_DENTRO_DO_BIMESTRE, doOutro.getId())))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void criarComObjetoDeOutraDisciplinaERejeitado() {
		Disciplina outraDisciplina = novaDisciplina("Matemática");
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager, outraDisciplina,
				TipoObjetoConhecimento.DISCIPLINA, "EF1", "Objeto " + UUID.randomUUID());

		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), disciplina.getId(),
				null, Set.of(objeto.getId()), Set.of());

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("não pertence à disciplina");
	}

	@Test
	void criarComObjetoInexistenteERejeitado() {
		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), disciplina.getId(),
				null, Set.of(UUID.randomUUID()), Set.of());

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RecursoNaoEncontradoException.class)
				.hasMessageContaining("objetos de conhecimento");
	}

	@Test
	void criarComHabilidadeInexistenteERejeitada() {
		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), disciplina.getId(),
				null, Set.of(), Set.of(UUID.randomUUID()));

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RecursoNaoEncontradoException.class)
				.hasMessageContaining("habilidades");
	}

	@Test
	void criarComDisciplinaInexistenteERejeitado() {
		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), UUID.randomUUID(),
				null, Set.of(), Set.of());

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RecursoNaoEncontradoException.class)
				.hasMessageContaining("Disciplina");
	}

	@Test
	void criarComObjetoDaDisciplinaAceita() {
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager, disciplina,
				TipoObjetoConhecimento.DISCIPLINA, "EF1", "Objeto " + UUID.randomUUID());

		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), disciplina.getId(),
				null, Set.of(objeto.getId()), Set.of());

		PlanoDeAula plano = criar(comando);

		assertThat(plano.getObjetosConhecimento())
				.extracting(ObjetoConhecimento::getId)
				.containsExactly(objeto.getId());
	}

	@Test
	void criarComHabilidadeDeComputacaoAceita() {
		Habilidade habilidade = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "EF" + codigoAleatorio(), "EF1");

		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), disciplina.getId(),
				null, Set.of(), Set.of(habilidade.getId()));

		PlanoDeAula plano = criar(comando);

		assertThat(plano.getHabilidades())
				.extracting(Habilidade::getId)
				.containsExactly(habilidade.getId());
	}

	@Test
	void criarComHabilidadeDeDisciplinaForaDaDisciplinaERejeitada() {
		Disciplina outraDisciplina = novaDisciplina("Matemática");
		ObjetoConhecimento objetoDeOutra = DadosTeste.objeto(entityManager, outraDisciplina,
				TipoObjetoConhecimento.DISCIPLINA, "EF1", "Objeto " + UUID.randomUUID());
		Habilidade habilidade = novaHabilidade(TipoObjetoConhecimento.DISCIPLINA,
				"EF" + codigoAleatorio());
		habilidade.getObjetos().add(objetoDeOutra);
		entityManager.persist(habilidade);

		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(), disciplina.getId(),
				null, Set.of(), Set.of(habilidade.getId()));

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Habilidade não pertence à disciplina");
	}

	@Test
	void arquivarPlanoMudaStatusERegistraAuditoria() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		PlanoDeAula arquivado = planoDeAulaService.arquivar(plano.getId(), professor.getId());

		assertThat(arquivado.getStatus()).isEqualTo(StatusPlanoDeAula.ARQUIVADO);
		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("PlanoDeAula", plano.getId()))
				.extracting(log -> log.getAcao())
				.contains("ARQUIVAR");
	}

	@Test
	void atualizarPlanoRegistraAuditoria() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		planoDeAulaService.atualizar(plano.getId(),
				comando(LocalDate.of(2026, 3, 11), null), professor.getId());

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("PlanoDeAula", plano.getId()))
				.extracting(LogAuditoria::getAcao)
				.contains("ATUALIZAR");
	}

	@Test
	void atualizarPlanoArquivadoERejeitado() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));
		planoDeAulaService.arquivar(plano.getId(), professor.getId());

		assertThatThrownBy(() -> planoDeAulaService.atualizar(plano.getId(),
				comando(LocalDate.of(2026, 3, 11), null), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("arquivado");
	}

	@Test
	void atualizarPlanoTrocaDadosEListas() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager, disciplina,
				TipoObjetoConhecimento.DISCIPLINA, "EF1", "Objeto " + UUID.randomUUID());
		Habilidade habilidade = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "EF" + codigoAleatorio(), "EF1");

		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula revisada", "Novo objetivo", "Nova metodologia", null, null, null,
				LocalDate.of(2026, 6, 1), 3, StatusPlanoDeAula.CONCLUIDO,
				turma.getId(), disciplina.getId(), null,
				Set.of(objeto.getId()), Set.of(habilidade.getId()));

		PlanoDeAula atualizado = planoDeAulaService.atualizar(
				plano.getId(), comando, professor.getId());

		assertThat(atualizado.getTitulo()).isEqualTo("Aula revisada");
		assertThat(atualizado.getStatus()).isEqualTo(StatusPlanoDeAula.CONCLUIDO);
		assertThat(atualizado.getBimestre()).isNull();
		assertThat(atualizado.getObjetosConhecimento())
				.extracting(ObjetoConhecimento::getId)
				.containsExactly(objeto.getId());
		assertThat(atualizado.getHabilidades())
				.extracting(Habilidade::getId)
				.containsExactly(habilidade.getId());
	}

	@Test
	void criarComStatusArquivadoERejeitado() {
		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, StatusPlanoDeAula.ARQUIVADO,
				turma.getId(), disciplina.getId(), null, Set.of(), Set.of());

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("arquivar");
	}

	@Test
	void criarComDuracaoInvalidaERejeitado() {
		DadosPlanoCommand comando = new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 0, null,
				turma.getId(), disciplina.getId(), null, Set.of(), Set.of());

		assertThatThrownBy(() -> criar(comando))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("duração");
	}

	@Test
	void planoDeOutroProfessorNaoEPossivelBuscar() {
		PlanoDeAula plano = criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		assertThatThrownBy(() -> planoDeAulaService.buscar(plano.getId(), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void listarIsolaPorProfessor() {
		criar(comando(DATA_DENTRO_DO_BIMESTRE, null));

		Escola escolaDoOutro = DadosTeste.escola(entityManager, outroProfessor);
		Turma turmaDoOutro = DadosTeste.turma(entityManager, escolaDoOutro);
		planoDeAulaService.criar(new DadosPlanoCommand(
				"Aula do outro", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turmaDoOutro.getId(),
				disciplina.getId(), null, Set.of(), Set.of()), outroProfessor.getId());

		Page<PlanoDeAula> pagina = planoDeAulaService.listar(
				new FiltroPlanoCommand(null, null, null, null, null, null, null),
				PageRequest.of(0, 10), professor.getId());

		assertThat(pagina.getTotalElements()).isEqualTo(1);
		assertThat(pagina.getContent().get(0).getUsuario().getId())
				.isEqualTo(professor.getId());
	}

	@Test
	void listarComBuscaTextualConsideraTodosOsRegistrosDoFiltro() {
		criar(comando(DATA_DENTRO_DO_BIMESTRE, null));
		planoDeAulaService.criar(new DadosPlanoCommand(
				"Aula exclusiva", "Objetivo", "Metodologia", null, null, null,
				DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(),
				disciplina.getId(), null, Set.of(), Set.of()), professor.getId());

		Page<PlanoDeAula> pagina = planoDeAulaService.listar(
				new FiltroPlanoCommand(null, null, null, null, null, null, "exclusiva"),
				PageRequest.of(0, 10), professor.getId());

		assertThat(pagina.getTotalElements()).isEqualTo(1);
		assertThat(pagina.getContent().get(0).getTitulo()).isEqualTo("Aula exclusiva");
	}

	@Test
	void listarComBuscaTextualRespeitaPaginacao() {
		for (int i = 1; i <= 3; i++) {
			String titulo = "Plano busca " + i;
			planoDeAulaService.criar(new DadosPlanoCommand(
					titulo, "Objetivo", "Metodologia", null, null, null,
					DATA_DENTRO_DO_BIMESTRE, 2, null, turma.getId(),
					disciplina.getId(), null, Set.of(), Set.of()), professor.getId());
		}

		Page<PlanoDeAula> pagina = planoDeAulaService.listar(
				new FiltroPlanoCommand(null, null, null, null, null, null, "busca"),
				PageRequest.of(0, 2), professor.getId());

		assertThat(pagina.getTotalElements()).isEqualTo(3);
		assertThat(pagina.getTotalPages()).isEqualTo(2);
		assertThat(pagina.getContent()).hasSize(2);
	}

	@Test
	void criarPlanoAdquireLockConsultivoDoProfessor() throws SQLException {
		Escola escolaDoOutro = DadosTeste.escola(entityManager, outroProfessor);
		Turma turmaDoOutro = DadosTeste.turma(entityManager, escolaDoOutro);
		entityManager.flush();

		planoDeAulaService.criar(new DadosPlanoCommand(
				"Aula do outro", "Objetivo", "Metodologia", null, null, null,
				LocalDate.of(2026, 6, 1), 2, null, turmaDoOutro.getId(),
				disciplina.getId(), null, Set.of(), Set.of()), outroProfessor.getId());

		assertThat(lockDoProfessorEstaAtivo(outroProfessor.getId())).isTrue();
	}

	@Test
	void arquivarPlanoAdquireLockConsultivoDoProfessor() throws SQLException {
		Escola escolaDoOutro = DadosTeste.escola(entityManager, outroProfessor);
		Turma turmaDoOutro = DadosTeste.turma(entityManager, escolaDoOutro);
		PlanoDeAula plano = DadosTeste.plano(entityManager, outroProfessor, turmaDoOutro,
				disciplina, LocalDate.of(2026, 6, 1));
		entityManager.flush();

		planoDeAulaService.arquivar(plano.getId(), outroProfessor.getId());

		assertThat(lockDoProfessorEstaAtivo(outroProfessor.getId())).isTrue();
	}

	private DadosPlanoCommand comando(LocalDate dataExecucao, UUID bimestreId) {
		return new DadosPlanoCommand(
				"Aula de teste", "Objetivo", "Metodologia", null, null, null,
				dataExecucao, 2, null, turma.getId(), disciplina.getId(),
				bimestreId, Set.of(), Set.of());
	}

	private PlanoDeAula criar(DadosPlanoCommand comando) {
		return planoDeAulaService.criar(comando, professor.getId());
	}

	private Disciplina novaDisciplina(String nome) {
		Disciplina nova = new Disciplina();
		nova.setNome(nome + " " + UUID.randomUUID());
		entityManager.persist(nova);
		return nova;
	}

	private Habilidade novaHabilidade(TipoObjetoConhecimento tipo, String codigo) {
		Habilidade habilidade = new Habilidade();
		habilidade.setTipo(tipo);
		habilidade.setCodigo(codigo);
		habilidade.setDescricao("Habilidade de teste " + codigo);
		habilidade.setEtapa("EF1");
		return habilidade;
	}

	private String codigoAleatorio() {
		return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "prof-" + UUID.randomUUID() + "@planejei.local", "hash", null));
	}

	/**
	 * Abre uma segunda conexão para tentar o mesmo lock consultivo.
	 *
	 * <p>Se a transação do teste já o detém, o PostgreSQL devolve
	 * {@code false}. Isso prova que a criação de plano adquiriu o lock sem
	 * depender de tempo ou de threads concorrentes.</p>
	 */
	private boolean lockDoProfessorEstaAtivo(UUID usuarioId) throws SQLException {
		try (Connection conexao = dataSource.getConnection();
				PreparedStatement comando = conexao.prepareStatement(
						"select pg_try_advisory_xact_lock(hashtext(cast(? as text)))")) {
			comando.setString(1, usuarioId.toString());
			try (ResultSet resultado = comando.executeQuery()) {
				resultado.next();
				return !resultado.getBoolean(1);
			}
		}
	}

}
