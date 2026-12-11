package br.edu.ufersa.planejei.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * CORS para o frontend web.
 *
 * <p>A autenticação usa {@code Authorization: Bearer}, não cookie, então
 * {@code allowCredentials} fica desligado. As origens são explícitas (sem
 * curinga) e configuráveis por ambiente. {@code Content-Disposition} é exposto
 * para que o navegador consiga ler o nome do arquivo no download.</p>
 */
@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig {

	@Bean
	public CorsConfigurationSource corsConfigurationSource(CorsProperties propriedades) {
		CorsConfiguration configuracao = new CorsConfiguration();
		configuracao.setAllowedOrigins(propriedades.origensPermitidas());
		configuracao.setAllowedMethods(
				List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuracao.setAllowedHeaders(
				List.of("Authorization", "Content-Type", "Accept"));
		configuracao.setExposedHeaders(List.of("Content-Disposition"));
		configuracao.setAllowCredentials(false);
		configuracao.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource origem = new UrlBasedCorsConfigurationSource();
		origem.registerCorsConfiguration("/api/**", configuracao);
		return origem;
	}

}
