package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.FalhaEnvioEmailException;
import br.edu.ufersa.planejei.common.exception.NaoAutenticadoException;
import br.edu.ufersa.planejei.common.exception.TokenInvalidoException;
import br.edu.ufersa.planejei.suporte.EmailDeTesteConfig;
import br.edu.ufersa.planejei.suporte.EmailEmMemoria;
import br.edu.ufersa.planejei.usuario.entity.TipoTokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.TokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.TokenAcessoRepository;
import br.edu.ufersa.planejei.usuario.service.RecuperacaoSenhaService;
import br.edu.ufersa.planejei.usuario.service.TokenAcessoService;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RF003: recuperação de senha com token temporário de uso único.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(EmailDeTesteConfig.class)
class Rf003RecuperacaoSenhaTest {

	private static final Pattern TOKEN_NA_URL = Pattern.compile("token=([A-Za-z0-9_-]+)");

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private RecuperacaoSenhaService recuperacaoService;

	@Autowired
	private TokenAcessoService tokenService;

	@Autowired
	private TokenAcessoRepository tokenRepository;

	@Autowired
	private EmailEmMemoria email;

	private Usuario professor;

	@BeforeEach
	void setUp() {
		email.limpar();
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor RF003", "rf003-" + UUID.randomUUID() + "@planejei.local",
				"hash-inicial", null));
	}

	@Test
	void solicitacaoCadastradaEnviaEmailComLinkESemRevelarTokenNaApi() {
		recuperacaoService.solicitar(professor.getEmail());

		assertThat(email.mensagens()).hasSize(1);
		EmailEmMemoria.Mensagem mensagem = email.mensagens().get(0);
		assertThat(mensagem.destinatario()).isEqualTo(professor.getEmail());
		String token = extrairToken(mensagem.corpo());

		assertThat(token).isNotBlank();
		assertThat(tokenRepository.findAll()).hasSize(1);
		assertThat(tokenRepository.findAll().get(0).getHash()).isEqualTo(hash(token));
		assertThat(tokenRepository.findAll().get(0).getHash()).isNotEqualTo(token);
		assertThat(RecuperacaoSenhaService.MENSAGEM_GENERICA)
				.contains("Se o e-mail estiver cadastrado");
	}

	@Test
	void emailNaoCadastradoNaoEnviaNadaEMesmaResposta() {
		recuperacaoService.solicitar("inexistente-" + UUID.randomUUID() + "@planejei.local");

		assertThat(email.mensagens()).isEmpty();
		assertThat(tokenRepository.findAll()).isEmpty();
	}

	@Test
	void tokenValidoDefineNovaSenhaEPodeAutenticar() {
		recuperacaoService.solicitar(professor.getEmail());
		String token = extrairToken(email.mensagens().get(0).corpo());
		String novaSenha = "NovaSenhaForte123";

		recuperacaoService.redefinir(token, novaSenha);

		assertThat(usuarioService.autenticar(professor.getEmail(), novaSenha).getId())
				.isEqualTo(professor.getId());
		assertThat(tokenRepository.findByHash(hash(token)).orElseThrow().getUsadoEm())
				.isNotNull();
	}

	@Test
	void tokenJaUtilizadoNaoPodeSerReutilizado() {
		recuperacaoService.solicitar(professor.getEmail());
		String token = extrairToken(email.mensagens().get(0).corpo());
		recuperacaoService.redefinir(token, "PrimeiraNovaSenha1");

		assertThatThrownBy(() -> recuperacaoService.redefinir(token, "OutraSenhaForte1"))
				.isInstanceOf(TokenInvalidoException.class)
				.hasMessageContaining("utilizado");
	}

	@Test
	void tokenExpiradoEhRecusado() {
		recuperacaoService.solicitar(professor.getEmail());
		String token = extrairToken(email.mensagens().get(0).corpo());
		TokenAcesso registro = tokenRepository.findByHash(hash(token)).orElseThrow();
		registro.setExpiraEm(Instant.now().minusSeconds(60));
		tokenRepository.save(registro);

		assertThatThrownBy(() -> recuperacaoService.redefinir(token, "SenhaDepois123"))
				.isInstanceOf(TokenInvalidoException.class)
				.hasMessageContaining("expirou");
	}

	@Test
	void novaSolicitacaoInvalidaTokenAnterior() {
		recuperacaoService.solicitar(professor.getEmail());
		String primeiro = extrairToken(email.mensagens().get(0).corpo());

		recuperacaoService.solicitar(professor.getEmail());
		String segundo = extrairToken(email.mensagens().get(1).corpo());

		assertThat(tokenRepository.findByHash(hash(primeiro)).orElseThrow().getUsadoEm())
				.isNotNull();
		assertThat(tokenRepository.findByHash(hash(segundo)).orElseThrow().getUsadoEm())
				.isNull();
		assertThatThrownBy(() -> recuperacaoService.redefinir(primeiro, "SenhaAntiga1"))
				.isInstanceOf(TokenInvalidoException.class);
	}

	@Test
	void tokenDeRecuperacaoNaoServeParaConfirmacaoDeEmail() {
		recuperacaoService.solicitar(professor.getEmail());
		String token = extrairToken(email.mensagens().get(0).corpo());

		assertThatThrownBy(() -> tokenService.validar(token, TipoTokenAcesso.CONFIRMACAO_EMAIL))
				.isInstanceOf(TokenInvalidoException.class)
				.hasMessageContaining("finalidade");
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void falhaNoEnvioNaoDeixaTokenPersistido() {
		email.falharProximosEnvios(true);

		assertThatThrownBy(() -> recuperacaoService.solicitar(professor.getEmail()))
				.isInstanceOf(FalhaEnvioEmailException.class);
		assertThat(tokenRepository.findAll()).isEmpty();
	}

	@Test
	void trocaAutenticadaDeSenhaContinuaExigindoSenhaAtual() {
		assertThatThrownBy(() -> usuarioService.alterarSenha(
				professor.getId(), "senha-errada", "NovaSenhaOk123"))
				.isInstanceOf(RuntimeException.class);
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
