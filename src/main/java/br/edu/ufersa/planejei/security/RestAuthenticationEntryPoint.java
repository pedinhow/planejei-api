package br.edu.ufersa.planejei.security;

import br.edu.ufersa.planejei.common.web.erro.CodigoErro;
import br.edu.ufersa.planejei.common.web.erro.ProblemaEscritor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Resposta 401 no formato {@code ProblemDetail}.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final ProblemaEscritor escritor;

	public RestAuthenticationEntryPoint(ProblemaEscritor escritor) {
		this.escritor = escritor;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		escritor.escrever(response, CodigoErro.NAO_AUTENTICADO,
				"Autenticação necessária", request);
	}

}
