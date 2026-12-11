package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP do catálogo de sugestões e da criação de atividades (RF020).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Rf020ControllerTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EntityManager entityManager;

	private Usuario professor;
	private PlanoDeAula plano;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "rf020-http-" + UUID.randomUUID() + "@planejei.local",
				"hash", null));
		Disciplina portugues = DadosTeste.portugues(entityManager);
		Escola escola = DadosTeste.escola(entityManager, professor);
		Turma turma = DadosTeste.turma(entityManager, escola, "A", "5º ano");
		plano = DadosTeste.plano(entityManager, professor, turma, portugues,
				LocalDate.of(2026, 5, 10));
	}

	@Test
	void listarSugestoesEhPublicoERetornaCatalogo() throws Exception {
		mockMvc.perform(get("/api/v1/atividades-sugeridas"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(4))
				.andExpect(jsonPath("$[*].id", hasItem("sug-debate-em-grupo")));
	}

	@Test
	void adicionarSugestaoAoPlanoViaHttp() throws Exception {
		mockMvc.perform(post("/api/v1/planos/{id}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"ignorada","avaliativa":false,"sugestaoId":"sug-projeto-pratico"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.sugerida").value(true))
				.andExpect(jsonPath("$.descricao").value(containsString("projeto prático")));
	}

	@Test
	void campoSugeridaDoClienteEhIgnorado() throws Exception {
		mockMvc.perform(post("/api/v1/planos/{id}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"Minha atividade","avaliativa":false,"sugerida":true}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.sugerida").value(false));
	}

	@Test
	void sugestaoInexistenteRetorna404() throws Exception {
		mockMvc.perform(post("/api/v1/planos/{id}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"x","avaliativa":false,"sugestaoId":"nao-existe"}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
	}

}
