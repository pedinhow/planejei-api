package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.security.TokenRevogado;
import br.edu.ufersa.planejei.security.TokenRevogadoRepository;
import br.edu.ufersa.planejei.security.TokenRevogacaoService;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.DadosCadastroCommand;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato de autenticação e perfil: cadastro, login, JWT e troca de senha.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AutenticacaoControllerTest extends TesteComAutenticacao {

	private static final String SENHA = "senha-segura-123";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	private LogAuditoriaRepository logAuditoriaRepository;

	@Autowired
	private TokenRevogadoRepository tokenRevogadoRepository;

	@Autowired
	private TokenRevogacaoService tokenRevogacaoService;

	@Autowired
	private EntityManager entityManager;

	@Test
	void cadastroRetorna201ComDadosPublicosESenhaEmHash() throws Exception {
		String email = "cadastro-" + UUID.randomUUID() + "@planejei.local";

		mockMvc.perform(post("/api/v1/auth/cadastro")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Maria","email":"%s","senha":"%s"}
								""".formatted(email.toUpperCase(), SENHA)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.nome").value("Maria"))
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.senhaHash").doesNotExist());

		Usuario salvo = usuarioRepository.findByEmailIgnoreCase(email).orElseThrow();
		assertThat(salvo.getSenhaHash()).isNotEqualTo(SENHA);
		assertThat(passwordEncoder.matches(SENHA, salvo.getSenhaHash())).isTrue();
	}

	@Test
	void cadastroComEmailDuplicadoRetorna409() throws Exception {
		String email = "duplicado-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);

		mockMvc.perform(post("/api/v1/auth/cadastro")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Outra","email":"%s","senha":"%s"}
								""".formatted(email, SENHA)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("CONFLITO"));
	}

	@Test
	void cadastroComSenhaCurtaRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/auth/cadastro")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Maria","email":"curta@planejei.local","senha":"123"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("senha")));
	}

	@Test
	void cadastroComSenhaAcimaDe72BytesRetorna400ComCampo() throws Exception {
		String senha = new String(Character.toChars(0x1F600)).repeat(30);

		mockMvc.perform(post("/api/v1/auth/cadastro")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Emoji","email":"emoji-%s@planejei.local","senha":"%s"}
								""".formatted(UUID.randomUUID(), senha)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("senha")));
	}

	@Test
	void loginRetornaTokenEDadosDoProfessor() throws Exception {
		String email = "login-" + UUID.randomUUID() + "@planejei.local";
		Usuario professor = criarProfessor(email, SENHA);

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"%s"}
								""".formatted(email, SENHA)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.tipo").value("Bearer"))
				.andExpect(jsonPath("$.expiraEm").exists())
				.andExpect(jsonPath("$.usuario.id").value(professor.getId().toString()))
				.andExpect(jsonPath("$.usuario.email").value(email));
	}

	@Test
	void loginComSenhaErradaRetorna401Generico() throws Exception {
		String email = "senha-errada-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"outra-senha"}
								""".formatted(email)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"))
				.andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
	}

	@Test
	void loginComEmailInexistenteRetornaMesmoErroGenerico() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"ninguem@planejei.local","senha":"qualquer-senha"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"))
				.andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
	}

	@Test
	void semTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/usuarios/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.type").value("about:blank"))
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
	}

	@Test
	void tokenInvalidoRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
	}

	@Test
	void tokenExpiradoRetorna401() throws Exception {
		Usuario professor = criarProfessor(
				"expirado-" + UUID.randomUUID() + "@planejei.local", SENHA);

		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenExpirado(professor)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
	}

	@Test
	void buscarPerfilRetornaProfessorAutenticado() throws Exception {
		Usuario professor = criarProfessor(
				"perfil-" + UUID.randomUUID() + "@planejei.local", SENHA);

		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(professor.getId().toString()))
				.andExpect(jsonPath("$.nome").value(professor.getNome()))
				.andExpect(jsonPath("$.email").value(professor.getEmail()))
				.andExpect(jsonPath("$.senhaHash").doesNotExist());
	}

	@Test
	void atualizarPerfilRetorna200() throws Exception {
		Usuario professor = criarProfessor(
				"atualizar-" + UUID.randomUUID() + "@planejei.local", SENHA);

		mockMvc.perform(put("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"Novo Nome","fotoUrl":"https://exemplo/foto.png"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Novo Nome"))
				.andExpect(jsonPath("$.fotoUrl").value("https://exemplo/foto.png"));
	}

	@Test
	void alterarSenhaRetorna204EPermiteLoginComNovaSenha() throws Exception {
		String email = "troca-" + UUID.randomUUID() + "@planejei.local";
		Usuario professor = criarProfessor(email, SENHA);

		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"%s","novaSenha":"senha-nova-456"}
								""".formatted(SENHA)))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"senha-nova-456"}
								""".formatted(email)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"%s"}
								""".formatted(email, SENHA)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void alterarSenhaComSenhaAtualErradaRetorna400() throws Exception {
		Usuario professor = criarProfessor(
				"senha-atual-" + UUID.randomUUID() + "@planejei.local", SENHA);

		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"errada","novaSenha":"senha-nova-456"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail").value("Senha atual incorreta"));
	}

	@Test
	void alterarSenhaComNovaSenhaAcimaDe72BytesRetorna400() throws Exception {
		Usuario professor = criarProfessor(
				"multibyte-" + UUID.randomUUID() + "@planejei.local", SENHA);
		String novaSenha = new String(Character.toChars(0x1F600)).repeat(30);

		mockMvc.perform(put("/api/v1/usuarios/me/senha")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"senhaAtual":"%s","novaSenha":"%s"}
								""".formatted(SENHA, novaSenha)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("novaSenha")));
	}

	@Test
	void loginRegistraAuditoriaComIp() throws Exception {
		String email = "auditoria-login-" + UUID.randomUUID() + "@planejei.local";
		Usuario professor = criarProfessor(email, SENHA);

		mockMvc.perform(post("/api/v1/auth/login")
						.with(request -> {
							request.setRemoteAddr("203.0.113.9");
							return request;
						})
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"%s"}
								""".formatted(email, SENHA)))
				.andExpect(status().isOk());

		List<LogAuditoria> logs = logAuditoriaRepository.findAll().stream()
				.filter(log -> "LOGIN".equals(log.getAcao())
						&& professor.getId().equals(log.getEntidadeId()))
				.toList();

		assertThat(logs).hasSize(1);
		assertThat(logs.get(0).getIp()).isEqualTo("203.0.113.9");
		assertThat(logs.get(0).getUsuario().getId()).isEqualTo(professor.getId());
	}

	@Test
	void loginInvalidoRegistraAuditoriaSemUsuarioComIp() throws Exception {
		String email = "auditoria-falha-" + UUID.randomUUID() + "@planejei.local";

		mockMvc.perform(post("/api/v1/auth/login")
						.with(request -> {
							request.setRemoteAddr("198.51.100.7");
							return request;
						})
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","senha":"senha-errada"}
								""".formatted(email)))
				.andExpect(status().isUnauthorized());

		List<LogAuditoria> logs = logAuditoriaRepository.findAll().stream()
				.filter(log -> "LOGIN_FALHA".equals(log.getAcao())
						&& log.getDetalhes().contains(email))
				.toList();

		assertThat(logs).hasSize(1);
		assertThat(logs.get(0).getUsuario()).isNull();
		assertThat(logs.get(0).getIp()).isEqualTo("198.51.100.7");
	}

	@Test
	void loginRegistraInicioDeSessaoComSessionId() throws Exception {
		String email = "sessao-inicio-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);

		String[] login = fazerLogin(email);
		String sessionId = login[1];

		List<LogAuditoria> inicios = logAuditoriaRepository.findAll().stream()
				.filter(log -> "LOGIN".equals(log.getAcao())
						&& log.getDetalhes().contains("\"sessionId\":\"" + sessionId + "\""))
				.toList();
		assertThat(inicios).hasSize(1);
		assertThat(inicios.get(0).getUsuario().getEmail()).isEqualTo(email);
		assertThat(inicios.get(0).getCriadoEm()).isNotNull();
	}

	@Test
	void loginsDiferentesGeramSessionIdsDiferentes() throws Exception {
		String email = "sessao-multipla-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);

		String primeiro = fazerLogin(email)[1];
		String segundo = fazerLogin(email)[1];

		assertThat(primeiro).isNotBlank();
		assertThat(segundo).isNotBlank();
		assertThat(primeiro).isNotEqualTo(segundo);
	}

	@Test
	void logoutRevogaTokenRegistraAuditoriaEMantemOutroTokenValido() throws Exception {
		String email = "sessao-fim-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);
		String[] login = fazerLogin(email);
		String[] outroLogin = fazerLogin(email);
		assertThat(outroLogin[0]).isNotEqualTo(login[0]);
		Instant expiraEmOriginal = jwtDecoder.decode(login[0]).getExpiresAt();

		mockMvc.perform(get("/api/v1/usuarios/me")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0]))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0])
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"sessionId\":\"" + login[1] + "\"}"))
				.andExpect(status().isNoContent());

		List<LogAuditoria> fins = logAuditoriaRepository.findAll().stream()
				.filter(log -> "FIM_SESSAO".equals(log.getAcao())
						&& UUID.fromString(login[1]).equals(log.getEntidadeId()))
				.toList();
		assertThat(fins).hasSize(1);
		assertThat(fins.get(0).getUsuario().getEmail()).isEqualTo(email);
		assertThat(fins.get(0).getDetalhes())
				.contains("\"sessionId\":\"" + login[1] + "\"");
		assertThat(fins.get(0).getCriadoEm()).isNotNull();

		List<TokenRevogado> revogados = tokenRevogadoRepository.findAll();
		assertThat(revogados).hasSize(1);
		assertThat(revogados.get(0).getTokenHash()).isEqualTo(sha256(login[0]));
		assertThat(revogados.get(0).getTokenHash()).doesNotContain(login[0]);
		assertThat(revogados.get(0).getExpiraEm()).isEqualTo(expiraEmOriginal);

		mockMvc.perform(get("/api/v1/usuarios/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0]))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/usuarios/me")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + outroLogin[0]))
				.andExpect(status().isOk());
	}

	@Test
	void logoutNaoEncerraSessaoDeOutroUsuario() throws Exception {
		String emailA = "sessao-a-" + UUID.randomUUID() + "@planejei.local";
		String emailB = "sessao-b-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(emailA, SENHA);
		criarProfessor(emailB, SENHA);
		String[] sessaoA = fazerLogin(emailA);
		String[] sessaoB = fazerLogin(emailB);

		mockMvc.perform(post("/api/v1/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + sessaoB[0])
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"sessionId\":\"" + sessaoA[1] + "\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));

		assertThat(logAuditoriaRepository.findAll().stream()
				.anyMatch(log -> "FIM_SESSAO".equals(log.getAcao())
						&& UUID.fromString(sessaoA[1]).equals(log.getEntidadeId())))
				.isFalse();
	}

	@Test
	void logoutRepetidoNaoGeraRegistroDuplicado() throws Exception {
		String email = "sessao-repetida-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);
		String[] login = fazerLogin(email);

		mockMvc.perform(post("/api/v1/auth/logout")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0])
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"sessionId\":\"" + login[1] + "\"}"))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/v1/auth/logout")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0])
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"sessionId\":\"" + login[1] + "\"}"))
				.andExpect(status().isUnauthorized());

		assertThat(logAuditoriaRepository.findAll().stream()
				.filter(log -> "FIM_SESSAO".equals(log.getAcao())
						&& UUID.fromString(login[1]).equals(log.getEntidadeId()))
				.toList()).hasSize(1);
	}

	@Test
	void limpezaRemoveRevogacoesExpiradasEPreservaAsVigentes() {
		Instant agora = Instant.now();
		TokenRevogado expirado = tokenRevogadoRepository.saveAndFlush(new TokenRevogado(
				"a".repeat(64), agora.minusSeconds(1), agora.minusSeconds(3600)));
		TokenRevogado vigente = tokenRevogadoRepository.saveAndFlush(new TokenRevogado(
				"b".repeat(64), agora.plusSeconds(3600), agora));

		tokenRevogacaoService.limparExpirados();

		assertThat(tokenRevogadoRepository.findById(expirado.getTokenHash())).isEmpty();
		assertThat(tokenRevogadoRepository.findById(vigente.getTokenHash())).isPresent();
	}

	@Test
	void logoutSemSessionIdRetorna400() throws Exception {
		String email = "sessao-sem-id-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);
		String[] login = fazerLogin(email);

		mockMvc.perform(post("/api/v1/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0])
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("VALIDACAO"))
				.andExpect(jsonPath("$.campos[*].campo", hasItem("sessionId")));
	}

	@Test
	void logoutComSessionIdInvalidoRetorna400() throws Exception {
		String email = "sessao-id-invalido-" + UUID.randomUUID() + "@planejei.local";
		criarProfessor(email, SENHA);
		String[] login = fazerLogin(email);

		mockMvc.perform(post("/api/v1/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + login[0])
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"sessionId\":\"nao-e-uuid\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"));
	}

	@Test
	void logoutSemAutenticacaoRetorna401() throws Exception {
		mockMvc.perform(post("/api/v1/auth/logout")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"sessionId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
	}

	private String[] fazerLogin(String email) throws Exception {
		String corpo = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return new String[] {
				extrairCampo(corpo, "token"),
				extrairCampo(corpo, "sessionId")
		};
	}

	private String extrairCampo(String json, String campo) {
		Matcher correspondencia = Pattern
				.compile("\"" + campo + "\":\"([^\"]+)\"")
				.matcher(json);
		assertThat(correspondencia.find())
				.as("Campo %s ausente na resposta: %s", campo, json)
				.isTrue();
		return correspondencia.group(1);
	}

	@Test
	void historicoDeSessoesDoProprioUsuarioDistingueEncerradaEIncompleta() throws Exception {
		Usuario professor = criarProfessor(
				"historico-" + UUID.randomUUID() + "@planejei.local", SENHA);
		UUID encerrada = UUID.randomUUID();
		UUID incompleta = UUID.randomUUID();
		registrarInicio(professor, encerrada);
		registrarInicio(professor, incompleta);
		registrarFim(professor, encerrada);

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[?(@.sessionId=='" + encerrada
						+ "')].situacao").value(hasItem("ENCERRADA")))
				.andExpect(jsonPath("$.content[?(@.sessionId=='" + incompleta
						+ "')].situacao")
						.value(hasItem("SEM_ENCERRAMENTO_REGISTRADO")));
	}

	@Test
	void historicoDeSessoesNaoIncluiOutroUsuario() throws Exception {
		Usuario professor = criarProfessor(
				"historico-a-" + UUID.randomUUID() + "@planejei.local", SENHA);
		Usuario outro = criarProfessor(
				"historico-b-" + UUID.randomUUID() + "@planejei.local", SENHA);
		registrarInicio(outro, UUID.randomUUID());
		registrarFim(outro, UUID.randomUUID());

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.content.length()").value(0));
	}

	@Test
	void historicoDeSessoesCalculaDuracaoComTimestampsRegistrados() throws Exception {
		Usuario professor = criarProfessor(
				"historico-duracao-" + UUID.randomUUID() + "@planejei.local", SENHA);
		UUID sessao = UUID.randomUUID();
		UUID inicioId = registrarInicio(professor, sessao);
		definirCriadoEm(inicioId, Instant.now().minusSeconds(60));
		registrarFim(professor, sessao);

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].situacao").value("ENCERRADA"))
				.andExpect(jsonPath("$.content[0].duracaoSegundos")
						.value(allOf(greaterThanOrEqualTo(55), lessThanOrEqualTo(65))));
	}

	@Test
	void historicoDeSessoesNaoPareaEventosComSidDiferente() throws Exception {
		Usuario professor = criarProfessor(
				"historico-sid-" + UUID.randomUUID() + "@planejei.local", SENHA);
		UUID inicio = UUID.randomUUID();
		registrarInicio(professor, inicio);
		registrarFim(professor, UUID.randomUUID());

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].sessionId").value(inicio.toString()))
				.andExpect(jsonPath("$.content[0].situacao")
						.value("SEM_ENCERRAMENTO_REGISTRADO"));
	}

	@Test
	void historicoDeSessoesEhPaginadoEOrdenado() throws Exception {
		Usuario professor = criarProfessor(
				"historico-pagina-" + UUID.randomUUID() + "@planejei.local", SENHA);
		registrarInicio(professor, UUID.randomUUID());
		registrarInicio(professor, UUID.randomUUID());
		registrarInicio(professor, UUID.randomUUID());

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.param("size", "2")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.page").value(0));
	}

	@Test
	void historicoDeSessoesMarcaDadosInconsistentesSemDuracao() throws Exception {
		Usuario professor = criarProfessor(
				"historico-inconsistente-" + UUID.randomUUID() + "@planejei.local", SENHA);
		UUID sessao = UUID.randomUUID();
		registrarInicio(professor, sessao);
		UUID fimId = registrarFim(professor, sessao);
		definirCriadoEm(fimId, Instant.now().minusSeconds(60));

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].situacao").value("INCONSISTENTE"))
				.andExpect(jsonPath("$.content[0].duracaoSegundos").doesNotExist());
	}

	@Test
	void historicoDeSessoesIgnoraDetalhesSemSessionId() throws Exception {
		Usuario professor = criarProfessor(
				"historico-detalhes-" + UUID.randomUUID() + "@planejei.local", SENHA);
		LogAuditoria legado = new LogAuditoria();
		legado.setUsuario(professor);
		legado.setAcao("LOGIN");
		legado.setEntidade("Usuario");
		legado.setEntidadeId(professor.getId());
		legado.setDetalhes("{}");
		logAuditoriaRepository.saveAndFlush(legado);

		mockMvc.perform(get("/api/v1/usuarios/me/sessoes")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.content.length()").value(0));
	}

	@Test
	void historicoDeSessoesSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/usuarios/me/sessoes"))
				.andExpect(status().isUnauthorized());
	}

	private UUID registrarInicio(Usuario usuario, UUID sessao) {
		return salvarLog(usuario, "LOGIN", "Usuario", usuario.getId(), sessao).getId();
	}

	private UUID registrarFim(Usuario usuario, UUID sessao) {
		return salvarLog(usuario, "FIM_SESSAO", "Sessao", sessao, sessao).getId();
	}

	private LogAuditoria salvarLog(Usuario usuario, String acao, String entidade,
			UUID entidadeId, UUID sessao) {
		LogAuditoria log = new LogAuditoria();
		log.setUsuario(usuario);
		log.setAcao(acao);
		log.setEntidade(entidade);
		log.setEntidadeId(entidadeId);
		log.setDetalhes("{\"sessionId\":\"" + sessao + "\"}");
		return logAuditoriaRepository.saveAndFlush(log);
	}

	private void definirCriadoEm(UUID logId, Instant instante) {
		entityManager.flush();
		entityManager.createNativeQuery(
				"update log_auditoria set criado_em = :instante where id = :id")
				.setParameter("instante", instante)
				.setParameter("id", logId)
				.executeUpdate();
		entityManager.clear();
	}

	private Usuario criarProfessor(String email, String senha) {
		return usuarioService.cadastrar(new DadosCadastroCommand(
				"Professor de Teste", email, senha));
	}

	private String tokenExpirado(Usuario usuario) {
		Instant agora = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("planejei")
				.subject(usuario.getId().toString())
				.issuedAt(agora.minusSeconds(7200))
				.expiresAt(agora.minusSeconds(3600))
				.build();
		return jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
	}

	private String sha256(String valor) throws NoSuchAlgorithmException {
		byte[] hash = MessageDigest.getInstance("SHA-256")
				.digest(valor.getBytes(StandardCharsets.UTF_8));
		return HexFormat.of().formatHex(hash);
	}

}
