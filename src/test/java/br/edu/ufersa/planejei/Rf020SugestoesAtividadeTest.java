package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.dto.SugestaoAtividadeResponse;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.AtividadeRepository;
import br.edu.ufersa.planejei.plano.service.AtividadeService;
import br.edu.ufersa.planejei.plano.service.CatalogoSugestoesService;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RF020: catálogo de sugestões de atividades e criação de atividades próprias.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class Rf020SugestoesAtividadeTest {

	@Autowired
	private CatalogoSugestoesService catalogo;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private AtividadeRepository atividadeRepository;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EntityManager entityManager;

	private Usuario professor;
	private Usuario outroProfessor;
	private PlanoDeAula plano;
	private PlanoDeAula planoDoOutro;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
		Disciplina portugues = DadosTeste.portugues(entityManager);
		plano = novoPlano(professor, portugues);
		planoDoOutro = novoPlano(outroProfessor, portugues);
	}

	@Test
	void catalogoContemSugestoesIniciais() {
		List<SugestaoAtividadeResponse> sugestoes = catalogo.listar();

		assertThat(sugestoes).hasSize(4);
		assertThat(sugestoes).extracting(SugestaoAtividadeResponse::id)
				.contains("sug-debate-em-grupo", "sug-quiz-interativo",
						"sug-projeto-pratico", "sug-resolucao-de-problemas");
		assertThat(sugestoes).allSatisfy(sugestao -> {
			assertThat(sugestao.titulo()).isNotBlank();
			assertThat(sugestao.descricao()).isNotBlank();
		});
	}

	@Test
	void adicionarSugestaoCopiaDescricaoEMarcaSugerida() {
		SugestaoAtividadeResponse sugestao = catalogo.buscar("sug-debate-em-grupo");

		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("texto do cliente será ignorado", false,
						sugestao.id()),
				professor.getId());

		assertThat(atividade.getDescricao()).isEqualTo(sugestao.descricao());
		assertThat(atividade.isSugerida()).isTrue();
	}

	@Test
	void editarAtividadeResultanteNaoAlteraCatalogoNemOutrasAtividades() {
		SugestaoAtividadeResponse sugestao = catalogo.buscar("sug-quiz-interativo");

		Atividade primeira = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("texto ignorado", false, sugestao.id()), professor.getId());
		Atividade segunda = atividadeService.adicionar(planoDoOutro.getId(),
				new DadosAtividadeCommand("texto ignorado", false, sugestao.id()), outroProfessor.getId());

		atividadeService.atualizar(primeira.getId(),
				new DadosAtividadeCommand("Quiz adaptado pela turma", true, null),
				professor.getId());

		assertThat(catalogo.buscar(sugestao.id()).descricao())
				.isEqualTo(sugestao.descricao());
		assertThat(atividadeRepository.findById(segunda.getId()).orElseThrow().getDescricao())
				.isEqualTo(sugestao.descricao());
		assertThat(atividadeRepository.findById(primeira.getId()).orElseThrow().getDescricao())
				.isEqualTo("Quiz adaptado pela turma");
	}

	@Test
	void criarAtividadePersonalizadaSemSugestao() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade própria do professor", false, null),
				professor.getId());

		assertThat(atividade.getDescricao()).isEqualTo("Atividade própria do professor");
		assertThat(atividade.isSugerida()).isFalse();
	}

	@Test
	void clienteNaoPodeMarcarAtividadeSugerida() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Personalizada", false, null), professor.getId());

		atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Personalizada alterada", false, null),
				professor.getId());

		assertThat(atividadeRepository.findById(atividade.getId()).orElseThrow().isSugerida())
				.isFalse();
	}

	@Test
	void sugestaoInexistenteEhRejeitada() {
		assertThatThrownBy(() -> atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("texto", false, "sug-inexistente"), professor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void isolamentoEntreProfessoresEPlanos() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Do professor", false, null), professor.getId());

		assertThatThrownBy(() -> atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Tentativa", false, null), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
		assertThatThrownBy(() -> atividadeService.remover(atividade.getId(), outroProfessor.getId()))
				.isInstanceOf(RecursoNaoEncontradoException.class);
		assertThat(atividadeRepository.findById(atividade.getId())).isPresent();
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "rf020-" + UUID.randomUUID() + "@planejei.local", "hash", null));
	}

	private PlanoDeAula novoPlano(Usuario usuario, Disciplina disciplina) {
		Escola escola = DadosTeste.escola(entityManager, usuario);
		Turma turma = DadosTeste.turma(entityManager, escola, "A", "5º ano");
		return DadosTeste.plano(entityManager, usuario, turma, disciplina,
				LocalDate.of(2026, 5, 10));
	}

}
