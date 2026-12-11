package br.edu.ufersa.planejei.common.web.erro;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Escreve um {@code ProblemDetail} diretamente na resposta.
 *
 * <p>Necessário nos handlers de segurança, que rodam antes do
 * {@code ApiExceptionHandler} e por isso não podem devolver o objeto pelo
 * ciclo normal do Spring MVC.</p>
 */
@Component
public class ProblemaEscritor {

	private final JsonMapper jsonMapper;

	public ProblemaEscritor(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	public void escrever(HttpServletResponse response, CodigoErro codigo,
			String detalhe, HttpServletRequest request) throws IOException {
		response.setStatus(codigo.status().value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		jsonMapper.writeValue(response.getOutputStream(),
				ProblemaFactory.corpo(codigo, detalhe, request));
	}

}
