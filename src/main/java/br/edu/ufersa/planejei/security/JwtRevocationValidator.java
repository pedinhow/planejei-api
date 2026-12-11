package br.edu.ufersa.planejei.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Rejeita tokens revogados; falha fechada se o armazenamento não responder. */
public class JwtRevocationValidator implements OAuth2TokenValidator<Jwt> {

	private static final Logger LOGGER = LoggerFactory.getLogger(JwtRevocationValidator.class);
	private static final OAuth2Error TOKEN_REVOGADO = new OAuth2Error(
			"invalid_token", "O token foi revogado", null);
	private static final OAuth2Error ERRO_CONSULTA = new OAuth2Error(
			"invalid_token", "Não foi possível validar o token", null);

	private final TokenRevogacaoService tokenRevogacaoService;

	public JwtRevocationValidator(TokenRevogacaoService tokenRevogacaoService) {
		this.tokenRevogacaoService = tokenRevogacaoService;
	}

	@Override
	public OAuth2TokenValidatorResult validate(Jwt jwt) {
		try {
			return tokenRevogacaoService.estaRevogado(jwt.getTokenValue())
					? OAuth2TokenValidatorResult.failure(TOKEN_REVOGADO)
					: OAuth2TokenValidatorResult.success();
		} catch (DataAccessException ex) {
			LOGGER.error("Falha ao consultar a revogação de JWT; autenticação recusada", ex);
			return OAuth2TokenValidatorResult.failure(ERRO_CONSULTA);
		}
	}

}
