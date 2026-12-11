package br.edu.ufersa.planejei.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Configuração de segurança da API.
 *
 * <p>A API é stateless: o JWT no header {@code Authorization} identifica o
 * professor e nenhuma sessão é criada. Cadastro, login, status, documentação e
 * os dados de referência (disciplinas e BNCC) são públicos; o restante exige
 * token válido. O isolamento por dono continua nos serviços. A API não mantém
 * sessão em memória, mas consulta a persistência de revogações durante a
 * validação do JWT para permitir logout efetivo.</p>
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

	private static final String[] ROTAS_PUBLICAS = {
			"/api/v1/auth/**",
			"/api/v1/status",
			"/api/v1/disciplinas/**",
			"/api/v1/bncc/**",
			"/api/v1/atividades-sugeridas",
			"/actuator/health",
			"/actuator/info",
			"/api-docs",
			"/api-docs/**",
			"/swagger-ui.html",
			"/swagger-ui/**",
			"/error"
	};

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http,
			RestAuthenticationEntryPoint entryPoint,
			RestAccessDeniedHandler deniedHandler) throws Exception {
		http
				.cors(Customizer.withDefaults())
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(sessao -> sessao
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(autorizacao -> autorizacao
						// logout está sob /auth/**, mas exige token: a regra
						// específica vem antes da regra pública.
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/logout").authenticated()
						.requestMatchers(ROTAS_PUBLICAS).permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(Customizer.withDefaults())
						.authenticationEntryPoint(entryPoint)
						.accessDeniedHandler(deniedHandler))
				.exceptionHandling(excecoes -> excecoes
						.authenticationEntryPoint(entryPoint)
						.accessDeniedHandler(deniedHandler));
		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(10);
	}

	@Bean
	public JwtEncoder jwtEncoder(JwtProperties propriedades) {
		JWKSource<SecurityContext> chave = new ImmutableSecret<>(chave(propriedades));
		return new NimbusJwtEncoder(chave);
	}

	@Bean
	public JwtDecoder jwtDecoder(JwtProperties propriedades,
			TokenRevogacaoService tokenRevogacaoService) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder
				.withSecretKey(chave(propriedades))
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		OAuth2TokenValidator<Jwt> validadores =
				new DelegatingOAuth2TokenValidator<>(
						JwtValidators.createDefaultWithIssuer(propriedades.emissor()),
						new JwtRevocationValidator(tokenRevogacaoService));
		decoder.setJwtValidator(validadores);
		return decoder;
	}

	private static SecretKey chave(JwtProperties propriedades) {
		return new SecretKeySpec(
				propriedades.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

}
