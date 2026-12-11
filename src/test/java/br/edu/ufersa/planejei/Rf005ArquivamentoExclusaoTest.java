package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.web.dto.ResumoExclusao;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.repository.EscolaRepository;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.repository.TurmaRepository;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RF005: ciclo de vida de escolas e turmas. A exclusão é bloqueada enquanto
 * existirem dependentes; planos são tratados individualmente.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class Rf005ArquivamentoExclusaoTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	@Autowired
	private PlanoDeAulaService planoService;

	@Autowired
	private EscolaRepository escolaRepository;

	@Autowired
	private TurmaRepository turmaRepository;

	@Autowired
	private PlanoDeAulaRepository planoRepository;

	@Autowired
	private MaterialApoioRepository materialRepository;

	private Usuario professor;
	private Usuario outroProfessor;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
	}

	@Test
	void arquivarEscolaOcultaDasListagensEPreservaTurmas() {
		Escola escola = criarEscola(professor, "Escola A");
		Turma turma = criarTurma(escola, "6º ano");

		escolaService.arquivar(escola.getId(), professor.getId());

		assertThat(escolaService.listar(professor.getId())).isEmpty();
		assertThat(turmaService.listarDoUsuario(professor.getId())).isEmpty();
		assertThat(turmaRepository.findById(turma.getId())).isPresent();
		assertThat(turma.isArquivado()).isFalse();

		escolaService.desarquivar(escola.getId(), professor.getId());

		assertThat(escolaService.listar(professor.getId()))
				.extracting(Escola::getId).contains(escola.getId());
		assertThat(turmaService.listarDoUsuario(professor.getId()))
				.extracting(Turma::getId).contains(turma.getId());
	}

	@Test
	void arquivarTurmaOcultaDaListagemEPreservaPlano() {
		Escola escola = criarEscola(professor, "Escola B");
		Turma turma = criarTurma(escola, "7º ano");
		PlanoDeAula plano = criarPlano(professor, turma);

		turmaService.arquivar(turma.getId(), professor.getId());

		assertThat(turmaService.listarDoUsuario(professor.getId())).isEmpty();
		assertThat(turmaService.listarArquivadas(professor.getId()))
				.extracting(Turma::getId).contains(turma.getId());
		assertThat(planoRepository.findById(plano.getId())).isPresent();

		turmaService.desarquivar(turma.getId(), professor.getId());
		assertThat(turmaService.listarDoUsuario(professor.getId()))
				.extracting(Turma::getId).contains(turma.getId());
	}

	@Test
	void escolaArquivadaNaoAceitaNovaTurma() {
		Escola escola = criarEscola(professor, "Escola C");
		escolaService.arquivar(escola.getId(), professor.getId());

		assertThatThrownBy(() -> criarTurma(escola, "8º ano"))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void turmaArquivadaNaoAceitaNovoPlano() {
		Escola escola = criarEscola(professor, "Escola D");
		Turma turma = criarTurma(escola, "9º ano");
		turmaService.arquivar(turma.getId(), professor.getId());
		Disciplina portugues = DadosTeste.portugues(entityManager);

		assertThatThrownBy(() -> planoService.criar(
				new DadosPlanoCommand("Plano novo", null, null, null, null, null,
						LocalDate.of(2026, 5, 10), 2,
						br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula.RASCUNHO,
						turma.getId(), portugues.getId(), null, Set.of(), Set.of()),
				professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void resumoDaExclusaoContaTurmasPlanosEMateriais() {
		Escola escola = criarEscola(professor, "Escola E");
		Turma turma = criarTurma(escola, "1º ano");
		PlanoDeAula plano = criarPlano(professor, turma);
		criarMaterial(plano);

		ResumoExclusao resumo = escolaService.resumoExclusao(escola.getId(), professor.getId());

		assertThat(resumo.turmas()).isEqualTo(1);
		assertThat(resumo.planos()).isEqualTo(1);
		assertThat(resumo.materiais()).isEqualTo(1);
		assertThat(resumo.temDependentes()).isTrue();
	}

	@Test
	void exclusaoDeEscolaComTurmasEhRecusada() {
		Escola escola = criarEscola(professor, "Escola F");
		criarTurma(escola, "2º ano");

		assertThatThrownBy(() -> escolaService.remover(
				escola.getId(), professor.getId(), false))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("1 turma");
		assertThat(escolaRepository.existsById(escola.getId())).isTrue();
	}

	@Test
	void exclusaoDeEscolaComTurmasEBloqueadaMesmoComConfirmacao() {
		Escola escola = criarEscola(professor, "Escola G");
		Turma turma = criarTurma(escola, "3º ano");
		UUID escolaId = escola.getId();

		entityManager.flush();
		entityManager.clear();

		assertThatThrownBy(() -> escolaService.remover(
				escolaId, professor.getId(), true))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("turma");

		assertThat(escolaRepository.existsById(escolaId)).isTrue();
		assertThat(turmaRepository.existsById(turma.getId())).isTrue();
	}

	@Test
	void exclusaoDeEscolaSemTurmasEPermitida() {
		Escola escola = criarEscola(professor, "Escola G2");
		UUID escolaId = escola.getId();

		escolaService.remover(escolaId, professor.getId(), false);

		assertThat(escolaRepository.existsById(escolaId)).isFalse();
	}

	@Test
	void exclusaoDeTurmaComPlanoArquivadoEBloqueadaMesmoComConfirmacao() {
		Escola escola = criarEscola(professor, "Escola H");
		Turma turma = criarTurma(escola, "4º ano");
		PlanoDeAula plano = criarPlano(professor, turma);
		planoService.arquivar(plano.getId(), professor.getId());
		UUID turmaId = turma.getId();

		entityManager.flush();
		entityManager.clear();

		assertThatThrownBy(() -> turmaService.remover(
				turmaId, professor.getId(), true))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("plano");

		assertThat(turmaRepository.existsById(turmaId)).isTrue();
		assertThat(planoRepository.existsById(plano.getId())).isTrue();
	}

	@Test
	void exclusaoDeTurmaSemPlanosEPermitida() {
		Escola escola = criarEscola(professor, "Escola H2");
		Turma turma = criarTurma(escola, "4º ano B");
		UUID turmaId = turma.getId();

		turmaService.remover(turmaId, professor.getId(), false);

		assertThat(turmaRepository.existsById(turmaId)).isFalse();
	}

	@Test
	void outroProfessorNaoPodeArquivarNemExcluir() {
		Escola escola = criarEscola(professor, "Escola I");
		Turma turma = criarTurma(escola, "5º ano");

		assertThatThrownBy(() -> escolaService.arquivar(escola.getId(), outroProfessor.getId()))
				.isInstanceOf(RuntimeException.class);
		assertThatThrownBy(() -> turmaService.arquivar(turma.getId(), outroProfessor.getId()))
				.isInstanceOf(RuntimeException.class);
		assertThatThrownBy(() -> escolaService.remover(
				escola.getId(), outroProfessor.getId(), true))
				.isInstanceOf(RuntimeException.class);
		assertThat(escolaRepository.existsById(escola.getId())).isTrue();
		assertThat(turmaRepository.existsById(turma.getId())).isTrue();
	}

	@Test
	void migrationV14CriouColunasArquivo() {
		Object escolaArquivado = entityManager.createNativeQuery(
				"select data_type from information_schema.columns "
						+ "where table_name = 'escola' and column_name = 'arquivado'")
				.getSingleResult();
		Object turmaArquivado = entityManager.createNativeQuery(
				"select data_type from information_schema.columns "
						+ "where table_name = 'turma' and column_name = 'arquivado'")
				.getSingleResult();

		assertThat(escolaArquivado.toString()).isEqualTo("boolean");
		assertThat(turmaArquivado.toString()).isEqualTo("boolean");
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "rf005-" + UUID.randomUUID() + "@planejei.local", "hash", null));
	}

	private Escola criarEscola(Usuario usuario, String nome) {
		return escolaService.criar(
				new DadosEscolaCommand(nome, null, null, null), usuario.getId());
	}

	private Turma criarTurma(Escola escola, String nome) {
		return turmaService.criar(
				new DadosTurmaCommand(nome, "5º ano", escola.getId()),
				escola.getUsuario().getId());
	}

	private PlanoDeAula criarPlano(Usuario usuario, Turma turma) {
		return DadosTeste.plano(entityManager, usuario, turma,
				DadosTeste.portugues(entityManager), LocalDate.of(2026, 5, 10));
	}

	private MaterialApoio criarMaterial(PlanoDeAula plano) {
		MaterialApoio material = new MaterialApoio();
		material.setNomeOriginal("material.pdf");
		material.setContentType("application/pdf");
		material.setTamanho(100);
		material.setCaminho(plano.getId() + "/" + UUID.randomUUID());
		material.setPlanoDeAula(plano);
		entityManager.persist(material);
		entityManager.flush();
		return material;
	}

}
