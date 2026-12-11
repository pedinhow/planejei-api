package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.suporte.EmailDeTesteConfig;
import br.edu.ufersa.planejei.suporte.EmailEmMemoria;
import br.edu.ufersa.planejei.usuario.entity.TokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.TokenAcessoRepository;
import br.edu.ufersa.planejei.usuario.service.RecuperacaoSenhaService;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.DadosCadastroCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP público da recuperação de senha (RF003).
 *
 * <p>Complementa {@link Rf003RecuperacaoSenhaTest}: aqui as rotas são exercitadas
 * por MockMvc, incluindo segurança, validação de DTO e formato de erro.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(EmailDeTesteConfig.class)
class Rf003HttpTest {

	private static final Pattern TOKEN_NA_URL = Pattern.compile("token=([A-Za-z0-9_-]+)");
	private static final String SENHA = "senha-segura-123";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private TokenAcessoRepository tokenRepository;

	@Autowired
	private EmailEmMemoria email;

	private Usuario professor;

	@BeforeEach
	void setUp() {
		email.limpar();
		professor = usuarioService.cadastrar(new DadosCadastroCommand(
				"Professor RF003 HTTP", "rf003-http-" + UUID.randomUUID() + "@planejei.local",
				SENHA));
	}

	@Test
	void solicitacaoComEmailCadastradoRetornaMensagemGenericaSemExporToken() throws Exception {
		mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mensagem")
						.value(RecuperacaoSenhaService.MENSAGEM_GENERICA))
				.andExpect(jsonPath("$.token").doesNotExist())
				.andExpect(jsonPath("$.hash").doesNotExist());

		assertThat(email.mensagens()).hasSize(1);
		assertThat(email.mensagens().get(0).destinatario()).isEqualTo(professor.getEmail());
		assertThat(email.mensagens().get(0).corpo()).contains("/redefinir-senha?token=");
	}

	@Test
	void emailNaoCadastradoProduzRespostaIdentica() throws Exception {
		String respondida = mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		String desconhecida = mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"inexistente-%s@planejei.local"}
								""".formatted(UUID.randomUUID())))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		assertThat(desconhecida).isEqualTo(respondida);
		assertThat(email.mensagens()).hasSize(1);
	}

	@Test
	void rotasDeRecuperacaoSaoPublicas() throws Exception {
		mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isOk());

		// Confirmação de e-mail também é pública: token inválido é 400, não 401.
		mockMvc.perform(post("/api/v1/auth/confirmar-email")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"token-inexistente"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"));
	}

	@Test
	void emailAusenteOuInvalidoRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("email")));

		mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"nao-e-um-email"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("email")));

		assertThat(email.mensagens()).isEmpty();
	}

	@Test
	void redefinicaoComTokenValidoMudaSenhaNoContratoHttp() throws Exception {
		String token = solicitarEExtrairToken();

		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"%s","novaSenha":"NovaSenhaForte123"}
								""".formatted(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mensagem").value("Senha redefinida com sucesso."));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"NovaSenhaForte123"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty());

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"%s"}
								""".formatted(professor.getEmail(), SENHA)))
				.andExpect(status().isUnauthorized());

		TokenAcesso registro = tokenRepository.findByHash(hash(token)).orElseThrow();
		assertThat(registro.getUsadoEm()).isNotNull();
	}

	@Test
	void tokenInvalidoRetorna400ComCodigoTokenInvalido() throws Exception {
		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"token-que-nao-existe","novaSenha":"NovaSenhaForte123"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"));
	}

	@Test
	void tokenExpiradoRetorna400ComCodigoTokenInvalido() throws Exception {
		String token = solicitarEExtrairToken();
		TokenAcesso registro = tokenRepository.findByHash(hash(token)).orElseThrow();
		registro.setExpiraEm(Instant.now().minusSeconds(60));
		tokenRepository.save(registro);

		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"%s","novaSenha":"NovaSenhaForte123"}
								""".formatted(token)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"))
				.andExpect(jsonPath("$.detail").value("Este token expirou"));
	}

	@Test
	void tokenJaUtilizadoRetorna400ComCodigoTokenInvalido() throws Exception {
		String token = solicitarEExtrairToken();
		String corpo = """
				{"token":"%s","novaSenha":"NovaSenhaForte123"}
				""".formatted(token);

		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"))
				.andExpect(jsonPath("$.detail").value("Este token já foi utilizado"));
	}

	@Test
	void camposDaRedefinicaoAusentesOuInvalidosRetornam400() throws Exception {
		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("token")))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("novaSenha")));

		mockMvc.perform(post("/api/v1/auth/redefinir-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"qualquer","novaSenha":"123"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("novaSenha")));
	}

	private String solicitarEExtrairToken() throws Exception {
		mockMvc.perform(post("/api/v1/auth/recuperar-senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isOk());

		Matcher matcher = TOKEN_NA_URL.matcher(email.mensagens().get(0).corpo());
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}

	private static String hash(String token) {
		try {
			byte[] resumo = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumo);
		} catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

}
