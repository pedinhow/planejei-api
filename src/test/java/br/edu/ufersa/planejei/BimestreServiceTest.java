package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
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
 * Regras de bimestre: sobreposição, arquivamento em cascata (RF009) e
 * reavaliação dos planos ao alterar as datas (RF007).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BimestreServiceTest {

	private static final LocalDate INICIO = LocalDate.of(2026, 2, 1);
	private static final LocalDate FIM = LocalDate.of(2026, 4, 30);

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
	private Turma turma;
	private Disciplina disciplina;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();

		Escola escola = DadosTeste.escola(entityManager, professor);
		turma = DadosTeste.turma(entityManager, escola);
		disciplina = DadosTeste.portugues(entityManager);
	}

	@Test
	void criarBimestreRegistraAuditoria() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		assertThat(bimestre.getId()).isNotNull();
		assertThat(bimestre.isArquivado()).isFalse();
		assertThat(bimestre.getUsuario().getId()).isEqualTo(professor.getId());

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("Bimestre", bimestre.getId()))
				.extracting(LogAuditoria::getAcao)
				.containsExactly("CRIAR");
	}

	@Test
	void criarBimestreSobrepostoERejeitado() {
		criar("1º bimestre", INICIO, FIM);

		assertThatThrownBy(() -> criar("2º bimestre",
				LocalDate.of(2026, 4, 30), LocalDate.of(2026, 8, 31)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("intervalo");
	}

	@Test
	void criarBimestreAdjacenteSemSobreposicaoFunciona() {
		criar("1º bimestre", INICIO, FIM);
		Bimestre segundo = criar("2º bimestre",
				LocalDate.of(2026, 5, 1), LocalDate.of(2026, 8, 31));

		assertThat(segundo.getId()).isNotNull();
	}

	@Test
	void criarComDataFimAnteriorAInicioERejeitado() {
		assertThatThrownBy(() -> criar("Inválido",
				LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("data final");
	}

	@Test
	void listarPaginadoIsolaPorProfessor() {
		criar("Meu bimestre", INICIO, FIM);
		bimestreService.criar(new DadosBimestreCommand(
				"Bimestre do outro", INICIO, FIM), outroProfessor.getId());

		Page<Bimestre> pagina = bimestreService.listar(
				professor.getId(), PageRequest.of(0, 10));

		assertThat(pagina.getTotalElements()).isEqualTo(1);
		assertThat(pagina.getContent().get(0).getNome()).isEqualTo("Meu bimestre");
	}

	@Test
	void bimestreDeOutroProfessorNaoEPossivelBuscar() {
		Bimestre bimestre = criar("Meu bimestre", INICIO, FIM);

		assertThatThrownBy(() -> bimestreService.buscar(bimestre.getId(), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void arquivarBimestreArquivaPlanosVinculados() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula plano = novoPlano(LocalDate.of(2026, 3, 10), null);
		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());

		Bimestre arquivado = bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(arquivado.isArquivado()).isTrue();
		assertThat(plano.getStatus()).isEqualTo(StatusPlanoDeAula.ARQUIVADO);
	}

	@Test
	void arquivarBimestreNaoArquivaPlanoDeOutroProfessor() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula doOutro = DadosTeste.plano(entityManager, outroProfessor, turma, disciplina,
				LocalDate.of(2026, 3, 10));
		doOutro.setBimestre(bimestre);

		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(doOutro.getStatus()).isEqualTo(StatusPlanoDeAula.RASCUNHO);
	}

	@Test
	void arquivarBimestreArquivaPlanoDoPeriodoComBimestreNulo() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula plano = DadosTeste.plano(entityManager, professor, turma, disciplina,
				LocalDate.of(2026, 3, 10));
		entityManager.flush();
		assertThat(plano.getBimestre()).isNull();

		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(plano.getStatus()).isEqualTo(StatusPlanoDeAula.ARQUIVADO);
	}

	@Test
	void arquivarBimestreArquivaPlanoVinculadoMesmoForaDoPeriodo() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula plano = DadosTeste.plano(entityManager, professor, turma, disciplina,
				LocalDate.of(2026, 7, 10));
		plano.setBimestre(bimestre);
		entityManager.flush();

		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(plano.getStatus()).isEqualTo(StatusPlanoDeAula.ARQUIVADO);
	}

	@Test
	void arquivarBimestreNaoArquivaPlanoSemBimestreForaDoPeriodo() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula plano = DadosTeste.plano(entityManager, professor, turma, disciplina,
				LocalDate.of(2026, 7, 10));
		entityManager.flush();
		assertThat(plano.getBimestre()).isNull();

		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(plano.getStatus()).isEqualTo(StatusPlanoDeAula.RASCUNHO);
	}

	@Test
	void arquivarAdquireLockConsultivoDoProfessor() throws SQLException {
		// Cria o bimestre direto no EntityManager para não adquirir o lock pelo
		// BimestreService.criar; assim o teste isola o arquivamento.
		Bimestre bimestre = DadosTeste.bimestre(entityManager, professor);
		entityManager.flush();

		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(lockDoProfessorEstaAtivo(professor.getId())).isTrue();
	}

	@Test
	void arquivarBimestreRegistraAuditoria() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("Bimestre", bimestre.getId()))
				.extracting(LogAuditoria::getAcao)
				.contains("ARQUIVAR");
	}

	@Test
	void desarquivarBimestreArquivadoVoltaAserVigente() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		bimestreService.arquivar(bimestre.getId(), professor.getId());
		assertThat(bimestreService.resolverVigente(professor.getId(),
				LocalDate.of(2026, 3, 10))).isEmpty();

		Bimestre reaberto = bimestreService.desarquivar(bimestre.getId(), professor.getId());

		assertThat(reaberto.isArquivado()).isFalse();
		assertThat(reaberto.getId()).isEqualTo(bimestre.getId());
		assertThat(bimestreService.resolverVigente(professor.getId(),
				LocalDate.of(2026, 3, 10)))
				.isPresent()
				.get()
				.extracting(Bimestre::getId)
				.isEqualTo(bimestre.getId());
	}

	@Test
	void desarquivarPreservaPlanosEVinculos() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula plano = novoPlano(LocalDate.of(2026, 3, 10), null);
		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());
		String tituloAntes = plano.getTitulo();
		LocalDate dataAntes = plano.getDataExecucao();

		bimestreService.arquivar(bimestre.getId(), professor.getId());
		bimestreService.desarquivar(bimestre.getId(), professor.getId());
		entityManager.flush();
		entityManager.clear();

		PlanoDeAula preservado = entityManager.find(PlanoDeAula.class, plano.getId());
		assertThat(preservado.getStatus()).isEqualTo(StatusPlanoDeAula.ARQUIVADO);
		assertThat(preservado.getBimestre().getId()).isEqualTo(bimestre.getId());
		assertThat(preservado.getTitulo()).isEqualTo(tituloAntes);
		assertThat(preservado.getDataExecucao()).isEqualTo(dataAntes);
	}

	@Test
	void desarquivarBimestreJaAtivoNaoRegistraAuditoriaDuplicada() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		Bimestre resultado = bimestreService.desarquivar(bimestre.getId(), professor.getId());

		assertThat(resultado.isArquivado()).isFalse();
		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("Bimestre", bimestre.getId()))
				.extracting(LogAuditoria::getAcao)
				.doesNotContain("DESARQUIVAR");
	}

	@Test
	void desarquivarBimestreDeOutroProfessorERejeitado() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		assertThatThrownBy(() -> bimestreService.desarquivar(
				bimestre.getId(), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void desarquivarBimestreInexistenteERejeitado() {
		assertThatThrownBy(() -> bimestreService.desarquivar(
				UUID.randomUUID(), professor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void desarquivarBimestreRegistraAuditoria() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		bimestreService.arquivar(bimestre.getId(), professor.getId());

		bimestreService.desarquivar(bimestre.getId(), professor.getId());

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("Bimestre", bimestre.getId()))
				.extracting(LogAuditoria::getAcao)
				.contains("DESARQUIVAR");
	}

	@Test
	void arquivarNovamenteAposDesarquivar() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		bimestreService.arquivar(bimestre.getId(), professor.getId());
		bimestreService.desarquivar(bimestre.getId(), professor.getId());

		Bimestre rearquivado = bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(rearquivado.isArquivado()).isTrue();
	}

	@Test
	void atualizarBimestreRegistraAuditoria() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		bimestreService.atualizar(bimestre.getId(),
				new DadosBimestreCommand("1º bimestre revisado", INICIO, FIM),
				professor.getId());

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("Bimestre", bimestre.getId()))
				.extracting(LogAuditoria::getAcao)
				.contains("ATUALIZAR");
	}

	@Test
	void criarBimestreAssociaPlanosExistentesPelaData() {
		PlanoDeAula plano = novoPlano(LocalDate.of(2026, 3, 10), null);
		assertThat(plano.getBimestre()).isNull();

		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		assertThat(plano.getBimestre()).isNotNull();
		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());
	}

	@Test
	void resolverVigenteEncontraPelaData() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);

		assertThat(bimestreService.resolverVigente(professor.getId(),
				LocalDate.of(2026, 3, 10)))
				.map(Bimestre::getId)
				.contains(bimestre.getId());

		assertThat(bimestreService.resolverVigente(professor.getId(),
				LocalDate.of(2026, 6, 1))).isEmpty();
	}

	@Test
	void bimestreArquivadoNaoContaComoVigente() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThat(bimestreService.resolverVigente(professor.getId(),
				LocalDate.of(2026, 3, 10))).isEmpty();
	}

	@Test
	void alterarDatasReavaliaPlanosPelaDataExecucao() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		PlanoDeAula plano = novoPlano(LocalDate.of(2026, 6, 15), null);
		assertThat(plano.getBimestre()).isNull();

		bimestreService.atualizar(bimestre.getId(),
				new DadosBimestreCommand("1º bimestre", INICIO, LocalDate.of(2026, 6, 30)),
				professor.getId());

		assertThat(plano.getBimestre()).isNotNull();
		assertThat(plano.getBimestre().getId()).isEqualTo(bimestre.getId());

		bimestreService.atualizar(bimestre.getId(),
				new DadosBimestreCommand("1º bimestre",
						LocalDate.of(2026, 7, 1), LocalDate.of(2026, 8, 31)),
				professor.getId());

		assertThat(plano.getBimestre()).isNull();
	}

	@Test
	void atualizarBimestreArquivadoERejeitado() {
		Bimestre bimestre = criar("1º bimestre", INICIO, FIM);
		bimestreService.arquivar(bimestre.getId(), professor.getId());

		assertThatThrownBy(() -> bimestreService.atualizar(bimestre.getId(),
				new DadosBimestreCommand("1º bimestre", INICIO, FIM), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("arquivado");
	}

	@Test
	void atualizarComSobreposicaoERejeitado() {
		Bimestre primeiro = criar("1º bimestre", INICIO, FIM);
		criar("2º bimestre", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 8, 31));

		assertThatThrownBy(() -> bimestreService.atualizar(primeiro.getId(),
				new DadosBimestreCommand("1º bimestre", INICIO, LocalDate.of(2026, 5, 10)),
				professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("intervalo");
	}

	private Bimestre criar(String nome, LocalDate inicio, LocalDate fim) {
		return bimestreService.criar(
				new DadosBimestreCommand(nome, inicio, fim), professor.getId());
	}

	private PlanoDeAula novoPlano(LocalDate dataExecucao, UUID bimestreId) {
		return planoDeAulaService.criar(new DadosPlanoCommand(
				"Aula de teste", "Objetivo", "Metodologia", null, null, null,
				dataExecucao, 2, null, turma.getId(), disciplina.getId(),
				bimestreId, Set.of(), Set.of()), professor.getId());
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "prof-" + UUID.randomUUID() + "@planejei.local", "hash", null));
	}

	/**
	 * Abre uma segunda conexão para tentar o mesmo lock consultivo.
	 *
	 * <p>Se a transação do teste já o detém, o PostgreSQL devolve
	 * {@code false}. Isso prova que o serviço adquiriu o lock sem depender de
	 * tempo ou de threads concorrentes.</p>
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
