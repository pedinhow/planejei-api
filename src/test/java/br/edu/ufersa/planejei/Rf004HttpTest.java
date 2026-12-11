package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.suporte.EmailDeTesteConfig;
import br.edu.ufersa.planejei.suporte.EmailEmMemoria;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.usuario.service.AlteracaoEmailService;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.DadosCadastroCommand;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP do perfil do professor (RF004).
 *
 * <p>Complementa {@link Rf004AlteracaoEmailTest} e os testes de controller de
 * autenticação: aqui todas as rotas são exercitadas por MockMvc, incluindo
 * segurança, validação e formato de resposta.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(EmailDeTesteConfig.class)
class Rf004HttpTest extends TesteComAutenticacao {

	private static final Pattern TOKEN_NA_URL = Pattern.compile("token=([A-Za-z0-9_-]+)");
	private static final String SENHA = "senha-segura-123";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EmailEmMemoria email;

	private Usuario professor;

	@BeforeEach
	void setUp() {
		email.limpar();
		professor = usuarioService.cadastrar(new DadosCadastroCommand(
				"Professor RF004 HTTP", "rf004-http-" + UUID.randomUUID() + "@planejei.local",
				SENHA));
	}

	@Test
	void perfilAutenticadoPodeSerConsultadoEAtualizadoSemAlterarEmail() throws Exception {
		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(professor.getId().toString()))
				.andExpect(jsonPath("$.nome").value("Professor RF004 HTTP"))
				.andExpect(jsonPath("$.email").value(professor.getEmail()))
				.andExpect(jsonPath("$.senhaHash").doesNotExist());

		mockMvc.perform(put("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Nome Atualizado","fotoUrl":"https://example.com/foto.png"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Nome Atualizado"))
				.andExpect(jsonPath("$.fotoUrl").value("https://example.com/foto.png"))
				.andExpect(jsonPath("$.email").value(professor.getEmail()));
	}

	@Test
	void perfilComNomeVazioOuFotoLongaRetorna400() throws Exception {
		mockMvc.perform(put("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"","fotoUrl":null}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("nome")));

		mockMvc.perform(put("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Nome Ok","fotoUrl":"%s"}
								""".formatted("x".repeat(501))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("fotoUrl")));
	}

	@Test
	void rotasDoPerfilSemTokenRetornam401() throws Exception {
		mockMvc.perform(get("/api/v1/usuarios/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));

		mockMvc.perform(put("/api/v1/usuarios/me")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Novo Nome"}
								"""))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"%s","novaSenha":"NovaSenhaForte123"}
								""".formatted(SENHA)))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/api/v1/usuarios/me/email")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"novoEmail":"outro@planejei.local"}
								"""))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/usuarios/me/email/pendente"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void solicitacaoDeAlteracaoDeEmailCriaPendenciaSemTrocarEmailAtual() throws Exception {
		String novo = "novo-" + UUID.randomUUID() + "@planejei.local";

		mockMvc.perform(post("/api/v1/usuarios/me/email")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"novoEmail":"%s"}
								""".formatted(novo)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mensagem")
						.value(AlteracaoEmailService.MENSAGEM_SOLICITACAO));

		assertThat(email.mensagens()).hasSize(1);
		assertThat(email.mensagens().get(0).destinatario()).isEqualTo(novo);
		assertThat(email.mensagens().get(0).corpo()).contains("/confirmar-email?token=");

		mockMvc.perform(get("/api/v1/usuarios/me/email/pendente")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(novo));

		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(professor.getEmail()));
	}

	@Test
	void solicitacaoDeEmailInvalidaOuJaUsadoRetorna400Ou409() throws Exception {
		mockMvc.perform(post("/api/v1/usuarios/me/email")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"novoEmail":"invalido"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("novoEmail")));

		mockMvc.perform(post("/api/v1/usuarios/me/email")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"novoEmail":"%s"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"));

		Usuario outro = usuarioService.cadastrar(new DadosCadastroCommand(
				"Outro", "ocupado-" + UUID.randomUUID() + "@planejei.local", SENHA));
		mockMvc.perform(post("/api/v1/usuarios/me/email")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"novoEmail":"%s"}
								""".formatted(outro.getEmail())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"));
	}

	@Test
	void confirmacaoPublicaPorTokenAtualizaEmailDoPerfil() throws Exception {
		String novo = "confirmado-" + UUID.randomUUID() + "@planejei.local";
		solicitarAlteracao(novo);
		String token = extrairToken(email.mensagens().get(0).corpo());

		mockMvc.perform(post("/api/v1/auth/confirmar-email")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"%s"}
								""".formatted(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mensagem")
						.value(AlteracaoEmailService.MENSAGEM_CONFIRMACAO));

		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(novo));
	}

	@Test
	void confirmacaoComTokenInvalidoOuAusenteRetorna400() throws Exception {
		mockMvc.perform(post("/api/v1/auth/confirmar-email")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"token-inexistente"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"));

		mockMvc.perform(post("/api/v1/auth/confirmar-email")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("token")));
	}

	@Test
	void trocaDeSenhaAutenticadaValidaSenhaAtualENova() throws Exception {
		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"%s","novaSenha":"NovaSenhaForte123"}
								""".formatted(SENHA)))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"NovaSenhaForte123"}
								""".formatted(professor.getEmail())))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"%s"}
								""".formatted(professor.getEmail(), SENHA)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void trocaDeSenhaComSenhaAtualIncorretaRetorna400() throws Exception {
		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"senha-errada","novaSenha":"NovaSenhaForte123"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail").value("Senha atual incorreta"));
	}

	@Test
	void trocaDeSenhaComCamposAusentesOuInvalidosRetorna400() throws Exception {
		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("senhaAtual")))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("novaSenha")));

		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"%s","novaSenha":"123"}
								""".formatted(SENHA)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("novaSenha")));
	}

	private void solicitarAlteracao(String novo) throws Exception {
		mockMvc.perform(post("/api/v1/usuarios/me/email")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"novoEmail":"%s"}
								""".formatted(novo)))
				.andExpect(status().isOk());
	}

	private String extrairToken(String corpo) {
		Matcher matcher = TOKEN_NA_URL.matcher(corpo);
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}

}
