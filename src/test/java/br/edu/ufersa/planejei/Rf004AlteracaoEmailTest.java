package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.TokenInvalidoException;
import br.edu.ufersa.planejei.suporte.EmailDeTesteConfig;
import br.edu.ufersa.planejei.suporte.EmailEmMemoria;
import br.edu.ufersa.planejei.usuario.entity.TipoTokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.TokenAcessoRepository;
import br.edu.ufersa.planejei.usuario.service.AlteracaoEmailService;
import br.edu.ufersa.planejei.usuario.service.TokenAcessoService;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RF004: alteração de e-mail com confirmação no novo endereço.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(EmailDeTesteConfig.class)
class Rf004AlteracaoEmailTest {

	private static final Pattern TOKEN_NA_URL = Pattern.compile("token=([A-Za-z0-9_-]+)");

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private AlteracaoEmailService alteracaoEmailService;

	@Autowired
	private TokenAcessoService tokenService;

	@Autowired
	private TokenAcessoRepository tokenRepository;

	@Autowired
	private EmailEmMemoria email;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private Usuario professor;
	private String emailAntigo;

	@BeforeEach
	void setUp() {
		email.limpar();
		emailAntigo = "rf004-" + UUID.randomUUID() + "@planejei.local";
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor RF004", emailAntigo, "hash-inicial", null));
	}

	@Test
	void solicitacaoEnviaLinkParaNovoEnderecoEAntigoContinuaAtivo() {
		String novo = "novo-" + UUID.randomUUID() + "@planejei.local";

		alteracaoEmailService.solicitar(professor.getId(), novo);

		assertThat(email.mensagens()).hasSize(1);
		assertThat(email.mensagens().get(0).destinatario()).isEqualTo(novo);
		assertThat(usuarioService.buscarPorId(professor.getId()).getEmail())
				.isEqualTo(emailAntigo);
		assertThat(alteracaoEmailService.emailPendente(professor.getId())).isEqualTo(novo);
	}

	@Test
	void confirmacaoAtualizaEmailSomenteDepoisDoLink() {
		String novo = "confirmado-" + UUID.randomUUID() + "@planejei.local";
		alteracaoEmailService.solicitar(professor.getId(), novo);
		String token = extrairToken(email.mensagens().get(0).corpo());

		alteracaoEmailService.confirmar(token);

		assertThat(usuarioService.buscarPorId(professor.getId()).getEmail()).isEqualTo(novo);
		assertThat(alteracaoEmailService.emailPendente(professor.getId())).isNull();
		assertThat(tokenRepository.findByHash(hash(token)).orElseThrow().getUsadoEm())
				.isNotNull();
	}

	@Test
	void emailJaUtilizadoBloqueiaSolicitacao() {
		Usuario outro = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Outro", "ocupado-" + UUID.randomUUID() + "@planejei.local",
				"hash", null));

		assertThatThrownBy(() -> alteracaoEmailService.solicitar(
				professor.getId(), outro.getEmail()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("cadastrado");
		assertThat(email.mensagens()).isEmpty();
	}

	@Test
	void emailJaUtilizadoEntreSolicitacaoEConfirmacaoBloqueiaConfirmacao() {
		String novo = "disputa-" + UUID.randomUUID() + "@planejei.local";
		alteracaoEmailService.solicitar(professor.getId(), novo);
		String token = extrairToken(email.mensagens().get(0).corpo());

		usuarioService.criarComHash(new NovoUsuarioCommand(
				"Outro", novo, "hash", null));

		assertThatThrownBy(() -> alteracaoEmailService.confirmar(token))
				.isInstanceOf(ConflitoException.class);
		assertThat(usuarioService.buscarPorId(professor.getId()).getEmail())
				.isEqualTo(emailAntigo);
	}

	@Test
	void tokenDeConfirmacaoNaoServeParaRecuperacaoDeSenha() {
		String novo = "cross-" + UUID.randomUUID() + "@planejei.local";
		alteracaoEmailService.solicitar(professor.getId(), novo);
		String token = extrairToken(email.mensagens().get(0).corpo());

		assertThatThrownBy(() -> tokenService.validar(token, TipoTokenAcesso.RECUPERACAO_SENHA))
				.isInstanceOf(TokenInvalidoException.class)
				.hasMessageContaining("finalidade");
	}

	@Test
	void novaSolicitacaoInvalidaTokenAnterior() {
		String primeiro = "um-" + UUID.randomUUID() + "@planejei.local";
		String segundo = "dois-" + UUID.randomUUID() + "@planejei.local";
		alteracaoEmailService.solicitar(professor.getId(), primeiro);
		String tokenAntigo = extrairToken(email.mensagens().get(0).corpo());

		alteracaoEmailService.solicitar(professor.getId(), segundo);
		String tokenNovo = extrairToken(email.mensagens().get(1).corpo());

		assertThat(tokenRepository.findByHash(hash(tokenAntigo)).orElseThrow().getUsadoEm())
				.isNotNull();
		assertThat(alteracaoEmailService.emailPendente(professor.getId())).isEqualTo(segundo);

		assertThatThrownBy(() -> alteracaoEmailService.confirmar(tokenAntigo))
				.isInstanceOf(TokenInvalidoException.class);

		alteracaoEmailService.confirmar(tokenNovo);
		assertThat(usuarioService.buscarPorId(professor.getId()).getEmail()).isEqualTo(segundo);
	}

	@Test
	void trocaAutenticadaDeSenhaPermaneceDisponivel() {
		Usuario comSenha = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Com senha", "senha-" + UUID.randomUUID() + "@planejei.local",
				passwordEncoder.encode("SenhaAtual123"),
				null));

		assertThat(usuarioService.autenticar(comSenha.getEmail(), "SenhaAtual123"))
				.isNotNull();
	}

	private String extrairToken(String corpo) {
		Matcher matcher = TOKEN_NA_URL.matcher(corpo);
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
