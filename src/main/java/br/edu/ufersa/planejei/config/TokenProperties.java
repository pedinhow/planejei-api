package br.edu.ufersa.planejei.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Validade dos tokens temporários de cada finalidade.
 */
@ConfigurationProperties(prefix = "planejei.token")
public record TokenProperties(Duration recuperacaoSenha, Duration confirmacaoEmail) {

	public TokenProperties {
		if (recuperacaoSenha == null || recuperacaoSenha.isZero() || recuperacaoSenha.isNegative()) {
			recuperacaoSenha = Duration.ofMinutes(30);
		}
		if (confirmacaoEmail == null || confirmacaoEmail.isZero() || confirmacaoEmail.isNegative()) {
			confirmacaoEmail = Duration.ofHours(24);
		}
	}

}
