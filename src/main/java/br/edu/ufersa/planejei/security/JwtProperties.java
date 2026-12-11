package br.edu.ufersa.planejei.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Configuração do JWT.
 *
 * <p>O segredo vem de {@code JWT_SECRET} e precisa ter pelo menos 32 bytes para
 * o HMAC-SHA256. O perfil de desenvolvimento e o de teste fornecem valores
 * próprios; em produção, a variável de ambiente é obrigatória.</p>
 */
@ConfigurationProperties(prefix = "planejei.jwt")
public record JwtProperties(
		String secret,
		Duration expiracao,
		String emissor) {

	public JwtProperties {
		if (secret == null || secret.isBlank()) {
			throw new IllegalArgumentException("planejei.jwt.secret é obrigatório");
		}
		if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalArgumentException(
					"planejei.jwt.secret precisa ter pelo menos 32 bytes");
		}
		if (expiracao == null) {
			expiracao = Duration.ofHours(2);
		}
		if (emissor == null || emissor.isBlank()) {
			emissor = "planejei";
		}
	}

}
