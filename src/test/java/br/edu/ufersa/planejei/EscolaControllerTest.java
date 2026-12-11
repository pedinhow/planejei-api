package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de escola: criação, leitura, atualização, remoção, validação e
 * isolamento entre professores.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EscolaControllerTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	private Usuario professor;
	private Usuario outroProfessor;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();
	}

	@Test
	void listarSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/escolas"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").exists());
	}

	@Test
	void criarEscolaRetorna201EVinculaProfessor() throws Exception {
		mockMvc.perform(post("/api/v1/escolas")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Escola Central","endereco":"Rua A","telefone":"84999990000","emailContato":"contato@exemplo.test"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/escolas/")))
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.nome").value("Escola Central"));

		mockMvc.perform(get("/api/v1/escolas").header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].nome").value("Escola Central"));

		mockMvc.perform(get("/api/v1/escolas").header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void buscarEscolaDeOutroProfessorRetorna404() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		mockMvc.perform(get("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void atualizarEscolaRetorna200() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		mockMvc.perform(put("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Escola Atualizada","endereco":"Rua B","telefone":null,"emailContato":null}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Escola Atualizada"))
				.andExpect(jsonPath("$.endereco").value("Rua B"));
	}

	@Test
	void removerEscolaRetorna204() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		mockMvc.perform(delete("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void removerEscolaComTurmaRetorna409() throws Exception {
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());
		turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()), professor.getId());

		mockMvc.perform(delete("/api/v1/escolas/{id}", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"))
				.andExpect(jsonPath("$.detail").value(containsString("turma")));
	}

	@Test
	void criarEscolaSemNomeRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/escolas")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("nome"));
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

}
