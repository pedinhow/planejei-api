package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de turma: criação aninhada à escola, listagem, atualização,
 * remoção e isolamento por vínculo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TurmaControllerTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	private Usuario professor;
	private Usuario outroProfessor;
	private Escola escola;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
		escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());
	}

	@Test
	void criarTurmaRetorna201() throws Exception {
		mockMvc.perform(post("/api/v1/escolas/{escolaId}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"A","anoSerie":"5º ano"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/turmas/")))
				.andExpect(jsonPath("$.nome").value("A"))
				.andExpect(jsonPath("$.escola.id").value(escola.getId().toString()));
	}

	@Test
	void listarTurmasPorEscolaRetorna200() throws Exception {
		turmaService.criar(new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());
		turmaService.criar(new DadosTurmaCommand("B", "6º ano", escola.getId()), professor.getId());

		mockMvc.perform(get("/api/v1/escolas/{escolaId}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nome").value("A"))
				.andExpect(jsonPath("$[1].nome").value("B"));
	}

	@Test
	void listarTodasAsTurmasDoProfessorRetorna200() throws Exception {
		turmaService.criar(new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());
		turmaService.criar(new DadosTurmaCommand("B", "6º ano", escola.getId()), professor.getId());

		mockMvc.perform(get("/api/v1/turmas")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nome").value("A"))
				.andExpect(jsonPath("$[1].nome").value("B"));
	}

	@Test
	void buscarTurmaDoProfessorRetorna200() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(get("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(turma.getId().toString()))
				.andExpect(jsonPath("$.escola.id").value(escola.getId().toString()));
	}

	@Test
	void listarTurmasSemVinculoRetorna403() throws Exception {
		mockMvc.perform(get("/api/v1/escolas/{escolaId}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isForbidden());
	}

	@Test
	void buscarTurmaDeOutroProfessorRetorna403() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(get("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isForbidden());
	}

	@Test
	void atualizarTurmaRetorna200() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"B","anoSerie":"6º ano","escolaId":"%s"}
								""".formatted(escola.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("B"))
				.andExpect(jsonPath("$.anoSerie").value("6º ano"));
	}

	@Test
	void removerTurmaComPlanoRetorna409() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());
		DadosTeste.plano(entityManager, professor, turma, DadosTeste.portugues(entityManager),
				LocalDate.of(2026, 3, 10));

		mockMvc.perform(delete("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"))
				.andExpect(jsonPath("$.detail").value(containsString("plano")));
	}

	@Test
	void removerTurmaSemPlanoRetorna204() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(delete("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void criarTurmaSemNomeRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/escolas/{escolaId}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"anoSerie\":\"5º ano\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("nome"));
	}

	@Test
	void moverTurmaComPlanoParaOutraEscolaPreservaPlanos() throws Exception {
		Escola outra = escolaService.criar(
				new DadosEscolaCommand("Escola Nova", null, null, null), professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());
		PlanoDeAula plano = DadosTeste.plano(entityManager, professor, turma,
				DadosTeste.portugues(entityManager), LocalDate.of(2026, 3, 10));
		String tituloAntes = plano.getTitulo();
		UUID planoId = plano.getId();

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"A","anoSerie":"5º ano","escolaId":"%s"}
								""".formatted(outra.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.escola.id").value(outra.getId().toString()));

		entityManager.flush();
		entityManager.clear();
		Turma transferida = entityManager.find(Turma.class, turma.getId());
		PlanoDeAula preservado = entityManager.find(PlanoDeAula.class, planoId);
		assertThat(transferida.getEscola().getId()).isEqualTo(outra.getId());
		assertThat(preservado.getTurma().getId()).isEqualTo(turma.getId());
		assertThat(preservado.getTitulo()).isEqualTo(tituloAntes);
		assertThat(preservado.getDataExecucao()).isEqualTo(LocalDate.of(2026, 3, 10));
	}

	@Test
	void moverTurmaSemPlanoParaOutraEscolaRetorna200() throws Exception {
		Escola outra = escolaService.criar(
				new DadosEscolaCommand("Escola Nova", null, null, null), professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"A","anoSerie":"5º ano","escolaId":"%s"}
								""".formatted(outra.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.escola.id").value(outra.getId().toString()));
	}

	@Test
	void moverTurmaDeOutroProfessorRetorna403() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());
		Escola outra = escolaService.criar(
				new DadosEscolaCommand("Escola Nova", null, null, null), professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"A","anoSerie":"5º ano","escolaId":"%s"}
								""".formatted(outra.getId())))
				.andExpect(status().isForbidden());
	}

	@Test
	void moverTurmaParaEscolaInexistenteRetorna403() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"A","anoSerie":"5º ano","escolaId":"%s"}
								""".formatted(UUID.randomUUID())))
				.andExpect(status().isForbidden());
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

}
