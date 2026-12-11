package br.edu.ufersa.planejei.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Origens autorizadas a consumir a API pelo navegador.
 *
 * <p>Lista vazia bloqueia qualquer origem cruzada. O frontend de
 * desenvolvimento costuma rodar em {@code localhost:5173} (Vite) ou
 * {@code localhost:3000} (Create React App).</p>
 */
@ConfigurationProperties(prefix = "planejei.cors")
public record CorsProperties(List<String> origensPermitidas) {

	public CorsProperties {
		if (origensPermitidas == null) {
			origensPermitidas = List.of();
		}
	}

}
