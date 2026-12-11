package br.edu.ufersa.planejei.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração dos e-mails e da URL pública do frontend usada nos links.
 *
 * <p>As credenciais SMTP ficam em {@code spring.mail.*} (variáveis de
 * ambiente). Aqui ficam apenas o remetente e a base dos links, para que o
 * provedor possa ser trocado sem alterar os serviços de recuperação e de
 * confirmação de e-mail.</p>
 */
@ConfigurationProperties(prefix = "planejei.email")
public record EmailProperties(String remetente, String frontendUrl) {

	public EmailProperties {
		if (remetente == null || remetente.isBlank()) {
			remetente = "Planejei <nao-responder@planejei.local>";
		}
		if (frontendUrl == null || frontendUrl.isBlank()) {
			frontendUrl = "http://localhost:5173";
		}
	}

	public String link(String caminho, String token) {
		return frontendUrl.replaceAll("/$", "") + caminho + "?token=" + token;
	}

}
