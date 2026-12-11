package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.AcessoNegadoException;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.repository.EscolaRepository;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.turma.entity.Turma;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regras de escola e turma: dono automático, isolamento por professor e
 * bloqueio de remoção quando há dependentes.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EscolaTurmaServiceTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	@Autowired
	private EscolaRepository escolaRepository;

	private Usuario professor;
	private Usuario outroProfessor;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
	}

	@Test
	void criarEscolaDefineProfessorComoDono() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", "Rua A", "84999990000", "contato@escola"),
				professor.getId());

		assertThat(escola.getUsuario().getId()).isEqualTo(professor.getId());
		assertThat(escolaService.listar(professor.getId()))
				.extracting(Escola::getId)
				.contains(escola.getId());
		assertThat(escolaService.listar(outroProfessor.getId())).isEmpty();
	}

	@Test
	void escolaDeOutroProfessorNaoEPossivelBuscar() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		assertThatThrownBy(() -> escolaService.buscar(escola.getId(), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);

		assertThatThrownBy(() -> escolaService.atualizar(escola.getId(),
				new DadosEscolaCommand("Alterada", null, null, null), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void removerEscolaSemTurmasFunciona() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		escolaService.remover(escola.getId(), professor.getId());

		assertThat(escolaRepository.existsById(escola.getId())).isFalse();
	}

	@Test
	void removerEscolaComTurmasEbloqueado() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());
		turmaService.criar(new DadosTurmaCommand("A", "5º ano", escola.getId()),
				professor.getId());

		assertThatThrownBy(() -> escolaService.remover(escola.getId(), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("possui turmas");
	}

	@Test
	void listarTurmasPorEscolaExigeVinculo() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		assertThatThrownBy(() -> turmaService.listarPorEscola(
				escola.getId(), outroProfessor.getId()))
				.isInstanceOf(AcessoNegadoException.class);
	}

	@Test
	void criarTurmaSemVinculoComEscolaENegado() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		assertThatThrownBy(() -> turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), outroProfessor.getId()))
				.isInstanceOf(AcessoNegadoException.class)
				.hasMessageContaining("vínculo");
	}

	@Test
	void listarTurmasIsolaPorProfessor() {
		Escola escolaDoProfessor = escolaService.criar(
				new DadosEscolaCommand("Escola A", null, null, null), professor.getId());
		Escola escolaDoOutro = escolaService.criar(
				new DadosEscolaCommand("Escola B", null, null, null), outroProfessor.getId());

		Turma minha = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escolaDoProfessor.getId()), professor.getId());
		turmaService.criar(
				new DadosTurmaCommand("B", "6º ano", escolaDoOutro.getId()), outroProfessor.getId());

		assertThat(turmaService.listarDoUsuario(professor.getId()))
				.extracting(Turma::getId)
				.containsExactly(minha.getId());
	}

	@Test
	void atualizarTurmaParaEscolaSemVinculoENegado() {
		Escola minha = escolaService.criar(
				new DadosEscolaCommand("Escola A", null, null, null), professor.getId());
		Escola doOutro = escolaService.criar(
				new DadosEscolaCommand("Escola B", null, null, null), outroProfessor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", minha.getId()), professor.getId());

		assertThatThrownBy(() -> turmaService.atualizar(turma.getId(),
				new DadosTurmaCommand("A", "5º ano", doOutro.getId()), professor.getId()))
				.isInstanceOf(AcessoNegadoException.class);
	}

	@Test
	void removerTurmaComPlanoEbloqueado() {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola A", null, null, null), professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());
		Disciplina disciplina = DadosTeste.portugues(entityManager);
		DadosTeste.plano(entityManager, professor, turma, disciplina, LocalDate.of(2026, 3, 10));

		assertThatThrownBy(() -> turmaService.remover(turma.getId(), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("possui planos");
	}

	@Test
	void moverTurmaComPlanoParaOutraEscolaPreservaPlanos() {
		Escola minha = escolaService.criar(
				new DadosEscolaCommand("Escola A", null, null, null), professor.getId());
		Escola outra = escolaService.criar(
				new DadosEscolaCommand("Escola B", null, null, null), professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", minha.getId()), professor.getId());
		Disciplina disciplina = DadosTeste.portugues(entityManager);
		PlanoDeAula plano = DadosTeste.plano(
				entityManager, professor, turma, disciplina, LocalDate.of(2026, 3, 10));
		String tituloAntes = plano.getTitulo();

		Turma atualizada = turmaService.atualizar(turma.getId(),
				new DadosTurmaCommand("A", "5º ano", outra.getId()), professor.getId());

		assertThat(atualizada.getId()).isEqualTo(turma.getId());
		assertThat(atualizada.getEscola().getId()).isEqualTo(outra.getId());
		entityManager.flush();
		entityManager.clear();
		PlanoDeAula preservado = entityManager.find(
				PlanoDeAula.class, plano.getId());
		assertThat(preservado.getTurma().getId()).isEqualTo(turma.getId());
		assertThat(preservado.getTitulo()).isEqualTo(tituloAntes);
	}

	@Test
	void moverTurmaParaEscolaArquivadaERejeitado() {
		Escola minha = escolaService.criar(
				new DadosEscolaCommand("Escola A", null, null, null), professor.getId());
		Escola arquivada = escolaService.criar(
				new DadosEscolaCommand("Escola B", null, null, null), professor.getId());
		escolaService.arquivar(arquivada.getId(), professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", minha.getId()), professor.getId());

		assertThatThrownBy(() -> turmaService.atualizar(turma.getId(),
				new DadosTurmaCommand("A", "5º ano", arquivada.getId()), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void atualizarTurmaInexistenteERejeitado() {
		assertThatThrownBy(() -> turmaService.atualizar(UUID.randomUUID(),
				new DadosTurmaCommand("A", "5º ano",
						escolaService.criar(new DadosEscolaCommand("Escola A", null, null, null),
								professor.getId()).getId()),
				professor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "prof-" + UUID.randomUUID() + "@planejei.local", "hash", null));
	}

}
