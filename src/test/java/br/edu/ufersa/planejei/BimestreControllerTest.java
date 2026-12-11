package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.turma.entity.Turma;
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

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de bimestre: criação, listagem paginada, atualização,
 * arquivamento e isolamento entre professores.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BimestreControllerTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private BimestreService bimestreService;

	private Usuario professor;
	private Usuario outroProfessor;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
	}

	@Test
	void listarSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/bimestres"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").exists());
	}

	@Test
	void criarBimestreRetorna201() throws Exception {
		mockMvc.perform(post("/api/v1/bimestres")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"1º bimestre","dataInicio":"2026-02-01","dataFim":"2026-04-30"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/bimestres/")))
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.nome").value("1º bimestre"))
				.andExpect(jsonPath("$.arquivado").value(false));
	}

	@Test
	void listarBimestresPaginado() throws Exception {
		bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());
		bimestreService.criar(new DadosBimestreCommand(
				"2º bimestre", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 7, 31)),
				professor.getId());

		mockMvc.perform(get("/api/v1/bimestres")
						.param("page", "0")
						.param("size", "1")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.content[0].nome").value("2º bimestre"));
	}

	@Test
	void atualizarBimestreRetorna200() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		mockMvc.perform(put("/api/v1/bimestres/{id}", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"1º bimestre revisado","dataInicio":"2026-02-01","dataFim":"2026-04-30"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("1º bimestre revisado"));
	}

	@Test
	void arquivarBimestreRetorna200EArquivaPlanos() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		Escola escola = DadosTeste.escola(entityManager, professor);
		Turma turma = DadosTeste.turma(entityManager, escola);
		PlanoDeAula plano = DadosTeste.plano(entityManager, professor, turma,
				DadosTeste.portugues(entityManager), LocalDate.of(2026, 3, 10));
		plano.setBimestre(bimestre);
		entityManager.flush();

		mockMvc.perform(post("/api/v1/bimestres/{id}/arquivar", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(true));

		assertEquals(StatusPlanoDeAula.ARQUIVADO, plano.getStatus());
	}

	@Test
	void desarquivarBimestreRetorna200EPermiteArquivarNovamente() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());
		mockMvc.perform(post("/api/v1/bimestres/{id}/arquivar", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(true));

		mockMvc.perform(post("/api/v1/bimestres/{id}/desarquivar", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(false))
				.andExpect(jsonPath("$.id").value(bimestre.getId().toString()));

		mockMvc.perform(post("/api/v1/bimestres/{id}/arquivar", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(true));
	}

	@Test
	void desarquivarSemTokenRetorna401() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		mockMvc.perform(post("/api/v1/bimestres/{id}/desarquivar", bimestre.getId()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void desarquivarBimestreDeOutroProfessorRetorna404() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		mockMvc.perform(post("/api/v1/bimestres/{id}/desarquivar", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void desarquivarBimestreInexistenteRetorna404() throws Exception {
		mockMvc.perform(post("/api/v1/bimestres/{id}/desarquivar", UUID.randomUUID())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void criarBimestreSobrepostoRetorna409() throws Exception {
		bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		mockMvc.perform(post("/api/v1/bimestres")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Bimestre sobreposto","dataInicio":"2026-04-01","dataFim":"2026-06-30"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(containsString("intervalo")));
	}

	@Test
	void buscarBimestreDeOutroProfessorRetorna404() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		mockMvc.perform(get("/api/v1/bimestres/{id}", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void criarBimestreSemNomeRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/bimestres")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"dataInicio":"2026-02-01","dataFim":"2026-04-30"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("nome"));
	}

	@Test
	void alterarDatasDoBimestreReavaliaPlanoViaHttp() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		Escola escola = DadosTeste.escola(entityManager, professor);
		Turma turma = DadosTeste.turma(entityManager, escola);
		PlanoDeAula plano = DadosTeste.plano(entityManager, professor, turma,
				DadosTeste.portugues(entityManager), LocalDate.of(2026, 5, 15));
		entityManager.flush();
		assertNull(plano.getBimestre());

		mockMvc.perform(put("/api/v1/bimestres/{id}", bimestre.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"1º bimestre","dataInicio":"2026-02-01","dataFim":"2026-06-30"}
								"""))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bimestre.id")
						.value(bimestre.getId().toString()));
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

}
