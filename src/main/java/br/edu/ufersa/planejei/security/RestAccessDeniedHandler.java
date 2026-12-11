package br.edu.ufersa.planejei.security;

import br.edu.ufersa.planejei.common.web.erro.CodigoErro;
import br.edu.ufersa.planejei.common.web.erro.ProblemaEscritor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Resposta 403 no formato {@code ProblemDetail}.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

	private final ProblemaEscritor escritor;

	public RestAccessDeniedHandler(ProblemaEscritor escritor) {
		this.escritor = escritor;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {
		escritor.escrever(response, CodigoErro.ACESSO_NEGADO,
				"Acesso negado", request);
	}

}
