package br.edu.ufersa.planejei.usuario.service;

import br.edu.ufersa.planejei.common.exception.TokenInvalidoException;
import br.edu.ufersa.planejei.config.TokenProperties;
import br.edu.ufersa.planejei.usuario.entity.TipoTokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.TokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.TokenAcessoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Emissão, validação e consumo de tokens temporários (RF003/RF004).
 *
 * <p>O valor em texto puro é gerado com {@link SecureRandom}, usado apenas para
 * compor o link e imediatamente descartado. O banco guarda somente o SHA-256.
 * Uma nova solicitação da mesma finalidade invalida as anteriores ainda não
 * usadas, garantindo uma política previsível de substituição.</p>
 */
@Service
public class TokenAcessoService {

	private static final SecureRandom ALEATORIO = new SecureRandom();
	private static final int BYTES_DO_TOKEN = 32;

	private final TokenAcessoRepository tokenRepository;
	private final TokenProperties properties;

	public TokenAcessoService(TokenAcessoRepository tokenRepository,
			TokenProperties properties) {
		this.tokenRepository = tokenRepository;
		this.properties = properties;
	}

	/**
	 * Emite um token e devolve o valor em texto puro, que deve ser usado apenas
	 * para montar o link enviado por e-mail.
	 */
	@Transactional
	public String emitir(Usuario usuario, TipoTokenAcesso tipo, String novoEmail) {
		invalidarAnteriores(usuario.getId(), tipo);

		byte[] bytes = new byte[BYTES_DO_TOKEN];
		ALEATORIO.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

		Duration validade = tipo == TipoTokenAcesso.RECUPERACAO_SENHA
				? properties.recuperacaoSenha()
				: properties.confirmacaoEmail();
		Instant agora = Instant.now();

		TokenAcesso registro = new TokenAcesso();
		registro.setUsuario(usuario);
		registro.setTipo(tipo);
		registro.setHash(hash(token));
		registro.setCriadoEm(agora);
		registro.setExpiraEm(agora.plus(validade));
		registro.setNovoEmail(tipo == TipoTokenAcesso.CONFIRMACAO_EMAIL ? novoEmail : null);
		tokenRepository.save(registro);

		return token;
	}

	@Transactional(readOnly = true)
	public TokenAcesso validar(String token, TipoTokenAcesso tipo) {
		if (token == null || token.isBlank()) {
			throw new TokenInvalidoException("Token inválido");
		}
		TokenAcesso registro = tokenRepository.findByHash(hash(token))
				.orElseThrow(() -> new TokenInvalidoException("Token inválido"));

		if (registro.getTipo() != tipo) {
			throw new TokenInvalidoException(
					"Este token não serve para esta finalidade");
		}
		if (registro.getUsadoEm() != null) {
			throw new TokenInvalidoException("Este token já foi utilizado");
		}
		if (registro.getExpiraEm().isBefore(Instant.now())) {
			throw new TokenInvalidoException("Este token expirou");
		}
		return registro;
	}

	@Transactional
	public void consumir(TokenAcesso registro) {
		registro.setUsadoEm(Instant.now());
	}

	@Transactional(readOnly = true)
	public String emailPendente(UUID usuarioId) {
		List<TokenAcesso> vigentes = tokenRepository.findVigentes(
				usuarioId, TipoTokenAcesso.CONFIRMACAO_EMAIL);
		return vigentes.stream()
				.filter(token -> token.getNovoEmail() != null)
				.filter(token -> !token.getExpiraEm().isBefore(Instant.now()))
				.findFirst()
				.map(TokenAcesso::getNovoEmail)
				.orElse(null);
	}

	private void invalidarAnteriores(UUID usuarioId, TipoTokenAcesso tipo) {
		Instant agora = Instant.now();
		for (TokenAcesso anterior : tokenRepository.findVigentes(usuarioId, tipo)) {
			anterior.setUsadoEm(agora);
		}
	}

	static String hash(String token) {
		try {
			byte[] resumo = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumo);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 indisponível", ex);
		}
	}

}
