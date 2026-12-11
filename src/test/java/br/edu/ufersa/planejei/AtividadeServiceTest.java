package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.AtividadeRepository;
import br.edu.ufersa.planejei.plano.service.AtividadeService;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regras da atividade: dono herdado do plano, plano arquivado e auditoria.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AtividadeServiceTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private PlanoDeAulaService planoDeAulaService;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private AtividadeRepository atividadeRepository;

	@Autowired
	private LogAuditoriaRepository logAuditoriaRepository;

	private Usuario professor;
	private Usuario outroProfessor;
	private PlanoDeAula planoDoProfessor;
	private PlanoDeAula planoDoOutro;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
		Disciplina disciplina = DadosTeste.portugues(entityManager);

		planoDoProfessor = novoPlano(professor, disciplina);
		planoDoOutro = novoPlano(outroProfessor, disciplina);
	}

	@Test
	void adicionarAtividadeRegistraAuditoria() {
		Atividade atividade = atividadeService.adicionar(planoDoProfessor.getId(),
				new DadosAtividadeCommand("Ler o texto", true, null), professor.getId());

		assertThat(atividade.getId()).isNotNull();
		assertThat(atividade.getDescricao()).isEqualTo("Ler o texto");
		assertThat(atividade.isAvaliativa()).isTrue();
		assertThat(atividade.isSugerida()).isFalse();
		assertThat(atividade.getPlanoDeAula().getId()).isEqualTo(planoDoProfessor.getId());

		assertThat(atividadeService.listar(planoDoProfessor.getId(), professor.getId()))
				.extracting(Atividade::getId)
				.containsExactly(atividade.getId());

		assertThat(logAuditoriaRepository
				.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc("Atividade", atividade.getId()))
				.extracting(log -> log.getAcao())
				.contains("CRIAR");
	}

	@Test
	void adicionarComDescricaoVaziaERejeitado() {
		assertThatThrownBy(() -> atividadeService.adicionar(planoDoProfessor.getId(),
				new DadosAtividadeCommand("  ", false, null), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("descricao");
	}

	@Test
	void adicionarEmPlanoArquivadoERejeitado() {
		planoDeAulaService.arquivar(planoDoProfessor.getId(), professor.getId());

		assertThatThrownBy(() -> atividadeService.adicionar(planoDoProfessor.getId(),
				new DadosAtividadeCommand("Ler o texto", false, null), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("arquivado");
	}

	@Test
	void listarPlanoDeOutroProfessorNaoEncontrado() {
		assertThatThrownBy(() -> atividadeService.listar(
				planoDoOutro.getId(), professor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void atualizarAtividadeDeOutroProfessorNaoEncontrada() {
		Atividade doOutro = atividadeService.adicionar(planoDoOutro.getId(),
				new DadosAtividadeCommand("Atividade do outro", false, null),
				outroProfessor.getId());

		assertThatThrownBy(() -> atividadeService.atualizar(doOutro.getId(),
				new DadosAtividadeCommand("Alterada", false, null), professor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void atualizarAtividadeAlteraCampos() {
		Atividade atividade = atividadeService.adicionar(planoDoProfessor.getId(),
				new DadosAtividadeCommand("Original", false, null), professor.getId());

		Atividade atualizada = atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Revisada", true, null), professor.getId());

		assertThat(atualizada.getDescricao()).isEqualTo("Revisada");
		assertThat(atualizada.isAvaliativa()).isTrue();
		// O cliente não pode transformar atividade própria em sugestão.
		assertThat(atualizada.isSugerida()).isFalse();
	}

	@Test
	void removerAtividadeRemoveDoBanco() {
		Atividade atividade = atividadeService.adicionar(planoDoProfessor.getId(),
				new DadosAtividadeCommand("Remover", false, null), professor.getId());

		atividadeService.remover(atividade.getId(), professor.getId());
		entityManager.flush();

		assertThat(atividadeRepository.findById(atividade.getId())).isEmpty();
	}

	@Test
	void removerAtividadeDePlanoArquivadoERejeitado() {
		Atividade atividade = atividadeService.adicionar(planoDoProfessor.getId(),
				new DadosAtividadeCommand("Remover", false, null), professor.getId());
		planoDeAulaService.arquivar(planoDoProfessor.getId(), professor.getId());

		assertThatThrownBy(() -> atividadeService.remover(atividade.getId(), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("arquivado");
	}

	private PlanoDeAula novoPlano(Usuario usuario, Disciplina disciplina) {
		Escola escola = DadosTeste.escola(entityManager, usuario);
		Turma turma = DadosTeste.turma(entityManager, escola);

		return planoDeAulaService.criar(new DadosPlanoCommand(
				"Aula", "Objetivo", "Metodologia", null, null, null,
				LocalDate.of(2026, 6, 1), 2, null, turma.getId(),
				disciplina.getId(), null, Set.of(), Set.of()), usuario.getId());
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "prof-" + UUID.randomUUID() + "@planejei.local", "hash", null));
	}

}

