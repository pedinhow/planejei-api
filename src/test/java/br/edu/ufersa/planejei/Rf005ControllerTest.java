package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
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

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP do RF005: arquivar/desarquivar, filtros de situação, resumo
 * de exclusão e confirmação explícita no backend.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Rf005ControllerTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	private Usuario professor;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "rf005-http-" + UUID.randomUUID() + "@planejei.local",
				"hash", null));
	}

	@Test
	void arquivarEDesarquivarEscolaPelosEndpoints() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola HTTP", null, null, null), professor.getId());

		mockMvc.perform(post("/api/v1/escolas/{id}/arquivar", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(true));

		mockMvc.perform(get("/api/v1/escolas").param("estado", "arquivados")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(escola.getId().toString()));

		mockMvc.perform(post("/api/v1/escolas/{id}/desarquivar", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(false));
	}

	@Test
	void arquivarEDesarquivarTurmaPelosEndpoints() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola HTTP 2", null, null, null), professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("6º ano", "6º ano", escola.getId()), professor.getId());

		mockMvc.perform(post("/api/v1/turmas/{id}/arquivar", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(true));

		mockMvc.perform(get("/api/v1/turmas").param("estado", "arquivados")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(turma.getId().toString()));

		mockMvc.perform(post("/api/v1/turmas/{id}/desarquivar", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.arquivado").value(false));
	}

	@Test
	void resumoDeExclusaoExpoeQuantidades() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola HTTP 3", null, null, null), professor.getId());
		turmaService.criar(new DadosTurmaCommand("7º ano", "7º ano", escola.getId()),
				professor.getId());

		mockMvc.perform(get("/api/v1/escolas/{id}/resumo-exclusao", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.turmas").value(1))
				.andExpect(jsonPath("$.planos").value(0))
				.andExpect(jsonPath("$.materiais").value(0));
	}

	@Test
	void exclusaoComTurmasRetorna409ComCodigo() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola HTTP 4", null, null, null), professor.getId());
		turmaService.criar(new DadosTurmaCommand("8º ano", "8º ano", escola.getId()),
				professor.getId());

		mockMvc.perform(delete("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"))
				.andExpect(jsonPath("$.detail", containsString("turma")));
	}

	@Test
	void exclusaoComTurmasEBloqueadaMesmoComConfirmacao() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola HTTP 5", null, null, null), professor.getId());
		turmaService.criar(new DadosTurmaCommand("9º ano", "9º ano", escola.getId()),
				professor.getId());

		mockMvc.perform(delete("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"confirmado":true}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"));
	}

	@Test
	void estadoInvalidoRetorna400() throws Exception {
		mockMvc.perform(get("/api/v1/escolas").param("estado", "invalido")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"));
	}

}
