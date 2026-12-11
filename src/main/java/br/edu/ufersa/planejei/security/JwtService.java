package br.edu.ufersa.planejei.security;

import br.edu.ufersa.planejei.usuario.entity.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Emissão de tokens JWT.
 *
 * <p>O token é stateless: carrega o UUID do professor no {@code sub}, além de
 * e-mail e nome para evitar consultas em telas simples. A expiração vem de
 * {@link JwtProperties}; não há refresh token nesta etapa.</p>
 */
@Service
public class JwtService {

	private final JwtEncoder encoder;
	private final JwtProperties propriedades;

	public JwtService(JwtEncoder encoder, JwtProperties propriedades) {
		this.encoder = encoder;
		this.propriedades = propriedades;
	}

	/**
	 * Emite token sem identificador de sessão — usado por testes e pelo suporte
	 * que não representa um login real.
	 */
	public TokenGerado gerar(Usuario usuario) {
		return gerar(usuario, null);
	}

	/**
	 * Emite token para um login específico. O {@code sid} identifica a sessão
	 * na auditoria; ele não altera a validade do token, que continua definida
	 * apenas por {@code exp}.
	 */
	public TokenGerado gerar(Usuario usuario, String sessionId) {
		Instant agora = Instant.now();
		Instant expiraEm = agora.plus(propriedades.expiracao());

		JwtClaimsSet.Builder construtor = JwtClaimsSet.builder()
				.issuer(propriedades.emissor())
				.subject(usuario.getId().toString())
				.issuedAt(agora)
				.expiresAt(expiraEm)
				.claim("email", usuario.getEmail())
				.claim("nome", usuario.getNome());
		if (sessionId != null && !sessionId.isBlank()) {
			construtor.claim("sid", sessionId);
		}
		JwtClaimsSet claims = construtor.build();

		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String valor = encoder.encode(JwtEncoderParameters.from(header, claims))
				.getTokenValue();
		return new TokenGerado(valor, expiraEm);
	}

}
