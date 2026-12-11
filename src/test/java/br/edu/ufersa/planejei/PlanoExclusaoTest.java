package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.AtividadeRepository;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.AtividadeService;
import br.edu.ufersa.planejei.plano.service.MaterialApoioService;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;
import br.edu.ufersa.planejei.plano.service.command.DadosMaterialCommand;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.plano.service.command.FiltroPlanoCommand;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exclusão permanente e individual de planos, em qualquer situação.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlanoExclusaoTest {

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
	private AtividadeService atividadeService;

	@Autowired
	private MaterialApoioService materialService;

	@Autowired
	private PlanoDeAulaRepository planoRepository;

	@Autowired
	private TurmaRepository turmaRepository;

	@Autowired
	private AtividadeRepository atividadeRepository;

	@Autowired
	private MaterialApoioRepository materialRepository;

	private Usuario professor;
	private Usuario outroProfessor;
	private Turma turma;
	private Disciplina portugues;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "exc-plano-" + UUID.randomUUID() + "@planejei.local", "hash", null));
		outroProfessor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Outro", "exc-plano-outro-" + UUID.randomUUID() + "@planejei.local", "hash", null));
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola exclusão", null, null, null), professor.getId());
		turma = turmaService.criar(
				new DadosTurmaCommand("6º ano", "6º ano", escola.getId()), professor.getId());
		portugues = DadosTeste.portugues(entityManager);
	}

	@Test
	void excluirPlanoRascunhoRemoveDependentesEPreservaTurma() {
		PlanoDeAula plano = criarPlano(StatusPlanoDeAula.RASCUNHO);
		UUID planoId = plano.getId();
		UUID atividadeId = atividadeService.adicionar(planoId,
				new DadosAtividadeCommand("Atividade", false, null), professor.getId()).getId();
		materialService.adicionar(planoId, new DadosMaterialCommand(
				"material.pdf", "application/pdf", 100,
				new ByteArrayInputStream("conteudo".getBytes())), professor.getId());
		entityManager.flush();
		entityManager.clear();

		planoService.remover(planoId, professor.getId());
		entityManager.flush();
		entityManager.clear();

		assertThat(planoRepository.existsById(planoId)).isFalse();
		assertThat(atividadeRepository.findById(atividadeId)).isEmpty();
		assertThat(materialRepository.countByPlanoDeAulaId(planoId)).isZero();
		assertThat(turmaRepository.existsById(turma.getId())).isTrue();
	}

	@Test
	void excluirPlanoConcluido() {
		PlanoDeAula plano = criarPlano(StatusPlanoDeAula.CONCLUIDO);

		planoService.remover(plano.getId(), professor.getId());
		entityManager.flush();

		assertThat(planoRepository.existsById(plano.getId())).isFalse();
	}

	@Test
	void excluirPlanoArquivado() {
		PlanoDeAula plano = criarPlano(StatusPlanoDeAula.RASCUNHO);
		planoService.arquivar(plano.getId(), professor.getId());
		entityManager.flush();

		planoService.remover(plano.getId(), professor.getId());
		entityManager.flush();

		assertThat(planoRepository.existsById(plano.getId())).isFalse();
	}

	@Test
	void outroProfessorNaoPodeExcluirPlano() {
		PlanoDeAula plano = criarPlano(StatusPlanoDeAula.RASCUNHO);

		assertThatThrownBy(() -> planoService.remover(plano.getId(), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);

		assertThat(planoRepository.existsById(plano.getId())).isTrue();
	}

	@Test
	void planoArquivadoFicaForaDaListagemPadrao() {
		criarPlano(StatusPlanoDeAula.RASCUNHO);
		PlanoDeAula arquivado = criarPlano(StatusPlanoDeAula.RASCUNHO);
		planoService.arquivar(arquivado.getId(), professor.getId());
		entityManager.flush();

		var ativos = planoService.listar(null, PageRequest.of(0, 20), professor.getId());
		var arquivados = planoService.listar(
				new FiltroPlanoCommand(null, null, null, null, null, StatusPlanoDeAula.ARQUIVADO, null),
				PageRequest.of(0, 20), professor.getId());

		assertThat(ativos.getContent()).extracting(PlanoDeAula::getId)
				.doesNotContain(arquivado.getId());
		assertThat(arquivados.getContent()).extracting(PlanoDeAula::getId)
				.containsExactly(arquivado.getId());
	}

	private PlanoDeAula criarPlano(StatusPlanoDeAula status) {
		return planoService.criar(new DadosPlanoCommand(
				"Plano " + UUID.randomUUID(), "Objetivo", "Metodologia",
				"Computador", "Texto", "BNCC", LocalDate.of(2026, 5, 10), 2,
				status, turma.getId(), portugues.getId(), null,
				Set.of(), Set.of()), professor.getId());
	}

}
