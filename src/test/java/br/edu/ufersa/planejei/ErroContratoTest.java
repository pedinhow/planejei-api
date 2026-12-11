package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato de erros da API no formato {@code ProblemDetail} (RFC 9457).
 *
 * <p>Verifica os status, as extensões {@code codigo}, {@code horario} e
 * {@code campos}, além da documentação global no OpenAPI.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@ExtendWith(OutputCaptureExtension.class)
@Import(ErroContratoTest.ControladorDeErroInterno.class)
class ErroContratoTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	@Autowired
	private BimestreService bimestreService;

	private Usuario professor;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

	@Test
	void semTokenRetorna401ComProblemDetail() throws Exception {
		mockMvc.perform(get("/api/v1/escolas"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.type").value("about:blank"))
				.andExpect(jsonPath("$.title").value("Não autenticado"))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").exists())
				.andExpect(jsonPath("$.instance").value("/api/v1/escolas"))
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"))
				.andExpect(jsonPath("$.horario").exists());
	}

	@Test
	void recursoInexistenteRetorna404ComProblemDetail() throws Exception {
		mockMvc.perform(get("/api/v1/escolas/{id}", UUID.randomUUID())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"))
				.andExpect(jsonPath("$.title").value("Recurso não encontrado"))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.traceId").doesNotExist());
	}

	@Test
	void semVinculoRetorna403ComProblemDetail() throws Exception {
		Usuario outro = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Outro Professor",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null), professor.getId());

		mockMvc.perform(get("/api/v1/escolas/{id}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outro)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"))
				.andExpect(jsonPath("$.title").value("Acesso negado"))
				.andExpect(jsonPath("$.status").value(403));
	}

	@Test
	void validacaoRetorna400ComCampos() throws Exception {
		mockMvc.perform(post("/api/v1/escolas")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("nome")));
	}

	@Test
	void conflitoDeSobreposicaoRetorna409() throws Exception {
		bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());

		mockMvc.perform(post("/api/v1/bimestres")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Sobreposto","dataInicio":"2026-04-01","dataFim":"2026-06-30"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value(containsString("intervalo")));
	}

	@Test
	void remocaoBloqueadaRetorna409() throws Exception {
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
	void parametroInvalidoRetorna400() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos").param("tipo", "INVALIDO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
				.andExpect(jsonPath("$.detail").value(containsString("tipo")));
	}

	@Test
	void ordenacaoInvalidaRetorna400() throws Exception {
		mockMvc.perform(get("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.param("sort", "naoExiste"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
				.andExpect(jsonPath("$.detail").value(containsString("naoExiste")));
	}

	@Test
	void formatoNaoAceitavelRetorna406() throws Exception {
		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.accept(MediaType.APPLICATION_XML))
				.andExpect(status().isNotAcceptable())
				.andExpect(jsonPath("$.codigo").value("NAO_ACEITAVEL"));
	}

	@Test
	void corpoInvalidoRetorna400() throws Exception {
		mockMvc.perform(post("/api/v1/escolas")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nome\":"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"));
	}

	@Test
	void metodoNaoSuportadoRetorna405() throws Exception {
		mockMvc.perform(patch("/api/v1/escolas")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.codigo").value("METODO_NAO_SUPORTADO"));
	}

	@Test
	void tipoDeMidiaNaoSuportadoRetorna415() throws Exception {
		mockMvc.perform(post("/api/v1/escolas")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.TEXT_PLAIN)
						.content("texto"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.codigo").value("TIPO_MIDIA_NAO_SUPORTADO"));
	}

	@Test
	void rotaInexistenteRetorna404() throws Exception {
		mockMvc.perform(get("/api/v1/rota-que-nao-existe")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
	}

	@Test
	void erroInternoRetorna500ComTraceIdSemVazarDetalhes(CapturedOutput output) throws Exception {
		MvcResult resultado = mockMvc.perform(get("/api/v1/teste/erro-interno")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.type").value("about:blank"))
				.andExpect(jsonPath("$.title").value("Erro interno"))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
				.andExpect(jsonPath("$.detail").value("Ocorreu um erro interno inesperado"))
				.andExpect(jsonPath("$.instance").value("/api/v1/teste/erro-interno"))
				.andExpect(jsonPath("$.horario").exists())
				.andExpect(jsonPath("$.traceId").value(matchesPattern(
						"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")))
				.andExpect(content().string(not(containsString("detalhe interno"))))
				.andReturn();

		String traceId = JsonPath.read(resultado.getResponse().getContentAsString(), "$.traceId");
		assertThat(traceId).isNotBlank();
		assertThat(output).contains(traceId);
		assertThat(output).contains("detalhe interno que não deve vazar");
	}

	@Test
	void openApiDocumentaSchemaProblemaERespostasComuns() throws Exception {
		mockMvc.perform(get("/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.components.schemas.Problema").exists())
				.andExpect(jsonPath("$.components.schemas.Problema.properties.codigo").exists())
				.andExpect(jsonPath("$.components.schemas.Problema.properties.traceId").exists())
				.andExpect(jsonPath("$.components.schemas.Problema.properties.campos").exists())
				.andExpect(jsonPath("$.components.schemas.Problema.properties.type.example")
						.value("about:blank"))
				.andExpect(jsonPath("$.info.contact.name")
						.value("Pedro Henrique Teixeira Torres"))
				.andExpect(jsonPath("$.info.contact.url").doesNotExist())
				.andExpect(content().string(not(containsString("planejei.app"))))
				.andExpect(content().string(not(containsString("github.com"))))
				.andExpect(jsonPath("$.paths['/api/v1/escolas'].post.responses['400']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/escolas'].post.responses['401']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/escolas'].post.responses['409']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/escolas'].post.responses['500']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/disciplinas'].get.responses['401']")
						.doesNotExist());
	}

	@TestConfiguration
	static class ControladorDeErroInterno {

		@Bean
		LancaErroInterno lancaErroInterno() {
			return new LancaErroInterno();
		}

	}

	@RestController
	static class LancaErroInterno {

		@GetMapping("/api/v1/teste/erro-interno")
		void erroInterno() {
			throw new IllegalStateException("detalhe interno que não deve vazar");
		}

	}

}
