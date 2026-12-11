package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP dos materiais de apoio: upload multipart, listagem, download,
 * remoção, isolamento por professor, plano arquivado e auditoria.
 *
 * <p>O limite é reduzido para 1 KB neste contexto para exercitar o 413 sem
 * criar arquivos grandes. O MockMvc não aplica o limite do servlet container,
 * então quem valida é o serviço, como em produção.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestPropertySource(properties = "planejei.upload.tamanho-maximo=1KB")
class MaterialControllerTest extends TesteComAutenticacao {

	private static final String IP = "203.0.113.10";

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

	@Autowired
	private PlanoDeAulaService planoDeAulaService;

	@Autowired
	private MaterialApoioRepository materialApoioRepository;

	@Autowired
	private LogAuditoriaRepository logAuditoriaRepository;

	private Usuario professor;
	private Usuario outroProfessor;
	private PlanoDeAula plano;
	private Turma turma;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();

		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null),
				professor.getId());
		turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()),
				professor.getId());

		plano = planoDeAulaService.criar(new DadosPlanoCommand(
				"Plano de leitura", null, null, null, null, null,
				LocalDate.of(2026, 3, 10), null, null,
				turma.getId(), DadosTeste.portugues(entityManager).getId(), null,
				Set.of(), Set.of()),
				professor.getId());
	}

	@Test
	void listarSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais", plano.getId()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void enviarListarEBuscarNoPlano() throws Exception {
		byte[] conteudo = "conteudo do plano".getBytes(StandardCharsets.UTF_8);

		MvcResult envio = enviarArquivo(professor, "plano.pdf", "application/pdf", conteudo)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nomeOriginal").value("plano.pdf"))
				.andExpect(jsonPath("$.contentType").value("application/pdf"))
				.andExpect(jsonPath("$.tamanho").value(conteudo.length))
				.andExpect(jsonPath("$.criadoEm").exists())
				.andReturn();

		String id = JsonPath.read(envio.getResponse().getContentAsString(), "$.id");
		assertThat(envio.getResponse().getHeader(HttpHeaders.LOCATION))
				.endsWith("/api/v1/planos/" + plano.getId() + "/materiais/" + id);

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(id));

		mockMvc.perform(get("/api/v1/planos/{planoId}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.materiais.length()").value(1))
				.andExpect(jsonPath("$.materiais[0].id").value(id))
				.andExpect(jsonPath("$.materiais[0].nomeOriginal").value("plano.pdf"));
	}

	@Test
	void buscarRetornaMetadadosPeloLocationDoUpload() throws Exception {
		byte[] conteudo = "conteudo do plano".getBytes(StandardCharsets.UTF_8);
		MvcResult envio = enviarArquivo(professor, "plano.pdf", "application/pdf", conteudo)
				.andExpect(status().isCreated())
				.andReturn();
		String id = JsonPath.read(envio.getResponse().getContentAsString(), "$.id");
		String location = envio.getResponse().getHeader(HttpHeaders.LOCATION);
		assertThat(location).isNotNull();

		mockMvc.perform(get(location)
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.nomeOriginal").value("plano.pdf"))
				.andExpect(jsonPath("$.contentType").value("application/pdf"))
				.andExpect(jsonPath("$.tamanho").value(conteudo.length))
				.andExpect(jsonPath("$.criadoEm").exists())
				.andExpect(jsonPath("$.caminho").doesNotExist())
				.andExpect(content().string(not(containsString("conteudo do plano"))));
	}

	@Test
	void buscarMaterialInexistenteRetorna404() throws Exception {
		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{materialId}",
						plano.getId(), UUID.randomUUID())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"))
				.andExpect(jsonPath("$.detail").value("Material não encontrado"));
	}

	@Test
	void outroProfessorNaoConsultaMetadados() throws Exception {
		String id = enviarComSucesso("plano.pdf", "application/pdf", new byte[]{1});

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{materialId}",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
	}

	@Test
	void materialDeOutroPlanoDoMesmoUsuarioRetorna404() throws Exception {
		String id = enviarComSucesso("plano.pdf", "application/pdf", new byte[]{1});
		PlanoDeAula outroPlano = planoDeAulaService.criar(new DadosPlanoCommand(
				"Outro plano", null, null, null, null, null,
				LocalDate.of(2026, 3, 11), null, null,
				turma.getId(), DadosTeste.portugues(entityManager).getId(), null,
				Set.of(), Set.of()),
				professor.getId());

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{materialId}",
						outroPlano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
	}

	@Test
	void planoArquivadoPermiteConsultarMetadados() throws Exception {
		String id = enviarComSucesso("plano.pdf", "application/pdf", new byte[]{1});
		planoDeAulaService.arquivar(plano.getId(), professor.getId());

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{materialId}",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id));
	}

	@Test
	void baixarRetornaConteudoEDisposicaoDeAnexo() throws Exception {
		byte[] conteudo = "conteudo do plano".getBytes(StandardCharsets.UTF_8);
		String id = enviarComSucesso("plano.pdf", "application/pdf", conteudo);

		MvcResult download = mockMvc.perform(
						get("/api/v1/planos/{planoId}/materiais/{id}/download",
								plano.getId(), id)
								.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						containsString("attachment")))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						containsString("plano.pdf")))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andReturn();

		assertThat(download.getResponse().getContentAsByteArray()).isEqualTo(conteudo);
	}

	@Test
	void removerRetorna204ERetiraDoBanco() throws Exception {
		String id = enviarComSucesso("plano.pdf", "application/pdf", new byte[]{1, 2, 3});

		mockMvc.perform(delete("/api/v1/planos/{planoId}/materiais/{id}",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNoContent());

		assertThat(materialApoioRepository.findById(UUID.fromString(id))).isEmpty();
	}

	@Test
	void tipoNaoPermitidoRetorna400() throws Exception {
		enviarArquivo(professor, "virus.exe", "application/octet-stream", new byte[]{1})
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail", containsString("não permitido")));
	}

	@Test
	void tipoDeclaradoIncompativelComExtensaoRetorna400() throws Exception {
		enviarArquivo(professor, "foto.png", "text/html", new byte[]{1})
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail", containsString("não corresponde")));
	}

	@Test
	void arquivoAcimaDoLimiteRetorna413() throws Exception {
		enviarArquivo(professor, "grande.pdf", "application/pdf", new byte[2048])
				.andExpect(status().isPayloadTooLarge())
				.andExpect(jsonPath("$.codigo").value("ARQUIVO_MUITO_GRANDE"));
	}

	@Test
	void arquivoVazioRetorna400() throws Exception {
		enviarArquivo(professor, "vazio.pdf", "application/pdf", new byte[0])
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail", containsString("vazio")));
	}

	@Test
	void parteArquivoAusenteRetorna400() throws Exception {
		mockMvc.perform(multipart("/api/v1/planos/{planoId}/materiais", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
				.andExpect(jsonPath("$.detail", containsString("arquivo")));
	}

	@Test
	void planoArquivadoRecusaUploadERemocaoMasPermiteDownload() throws Exception {
		String id = enviarComSucesso("plano.pdf", "application/pdf", new byte[]{1, 2, 3});
		planoDeAulaService.arquivar(plano.getId(), professor.getId());

		enviarArquivo(professor, "outro.pdf", "application/pdf", new byte[]{4})
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"));

		mockMvc.perform(delete("/api/v1/planos/{planoId}/materiais/{id}",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"));

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{id}/download",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk());
	}

	@Test
	void outroProfessorNaoAcessaNemAnexa() throws Exception {
		String id = enviarComSucesso("plano.pdf", "application/pdf", new byte[]{1});

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{id}/download",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());

		mockMvc.perform(delete("/api/v1/planos/{planoId}/materiais/{id}",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());

		enviarArquivo(outroProfessor, "plano.pdf", "application/pdf", new byte[]{1})
				.andExpect(status().isNotFound());
	}

	@Test
	void nomeComTravessiaDeDiretorioEhSanitizado() throws Exception {
		MvcResult envio = enviarArquivo(professor, "../../etc/passwd.pdf",
				"application/pdf", new byte[]{1})
				.andExpect(status().isCreated())
				.andReturn();

		String nome = JsonPath.read(envio.getResponse().getContentAsString(), "$.nomeOriginal");
		assertThat(nome).isEqualTo("passwd.pdf");
	}

	@Test
	void auditoriaRegistraUploadDownloadERemocaoComIp() throws Exception {
		MvcResult envio = mockMvc.perform(
						multipart("/api/v1/planos/{planoId}/materiais", plano.getId())
								.file(new MockMultipartFile("arquivo", "plano.pdf",
										"application/pdf", new byte[]{1, 2, 3}))
								.header(HttpHeaders.AUTHORIZATION, token(professor))
								.with(request -> {
									request.setRemoteAddr(IP);
									return request;
								}))
				.andExpect(status().isCreated())
				.andReturn();
		String id = JsonPath.read(envio.getResponse().getContentAsString(), "$.id");

		mockMvc.perform(get("/api/v1/planos/{planoId}/materiais/{id}/download",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.with(request -> {
							request.setRemoteAddr(IP);
							return request;
						}))
				.andExpect(status().isOk());

		mockMvc.perform(delete("/api/v1/planos/{planoId}/materiais/{id}",
						plano.getId(), id)
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.with(request -> {
							request.setRemoteAddr(IP);
							return request;
						}))
				.andExpect(status().isNoContent());

		List<LogAuditoria> logs = logAuditoriaRepository.findAll().stream()
				.filter(log -> "MaterialApoio".equals(log.getEntidade())
						&& UUID.fromString(id).equals(log.getEntidadeId()))
				.toList();

		assertThat(logs).extracting(LogAuditoria::getAcao)
				.containsExactlyInAnyOrder("UPLOAD", "DOWNLOAD", "REMOVER");
		assertThat(logs).allSatisfy(log -> assertThat(log.getIp()).isEqualTo(IP));
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"p-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

	private ResultActions enviarArquivo(Usuario usuario, String nome, String contentType,
			byte[] conteudo) throws Exception {
		return mockMvc.perform(multipart("/api/v1/planos/{planoId}/materiais", plano.getId())
				.file(new MockMultipartFile("arquivo", nome, contentType, conteudo))
				.header(HttpHeaders.AUTHORIZATION, token(usuario)));
	}

	private String enviarComSucesso(String nome, String contentType, byte[] conteudo)
			throws Exception {
		MvcResult envio = enviarArquivo(professor, nome, contentType, conteudo)
				.andExpect(status().isCreated())
				.andReturn();
		return JsonPath.read(envio.getResponse().getContentAsString(), "$.id");
	}

}
