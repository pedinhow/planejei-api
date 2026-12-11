package br.edu.ufersa.planejei.common.web.erro;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fábrica de respostas de erro no formato {@link ProblemDetail}.
 *
 * <p>Centraliza os campos comuns para que todos os erros da API tenham o mesmo
 * formato: {@code type} (sempre {@code about:blank}), {@code title},
 * {@code status}, {@code detail}, {@code instance} e as extensões
 * {@code codigo}, {@code horario} e {@code campos} (esta última só em erros de
 * validação).</p>
 */
public final class ProblemaFactory {

	private static final String TIPO_PADRAO = "about:blank";

	private ProblemaFactory() {
	}

	public static ProblemDetail criar(CodigoErro codigo, String detalhe,
			HttpServletRequest request) {
		return criar(codigo, detalhe, request, List.of());
	}

	public static ProblemDetail criar(CodigoErro codigo, String detalhe,
			HttpServletRequest request, List<CampoErro> campos) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(codigo.status(), detalhe);
		problema.setType(URI.create(TIPO_PADRAO));
		problema.setTitle(codigo.titulo());
		problema.setInstance(URI.create(request.getRequestURI()));
		problema.setProperty("codigo", codigo.name());
		problema.setProperty("horario", Instant.now());
		if (!campos.isEmpty()) {
			problema.setProperty("campos", List.copyOf(campos));
		}
		return problema;
	}

	/**
	 * Mesmo corpo de {@link #criar}, em mapa.
	 *
	 * <p>Usado fora do ciclo do Spring MVC, como nos handlers de segurança, onde
	 * não há um {@code ProblemDetail} sendo devolvido por um controller.</p>
	 */
	public static Map<String, Object> corpo(CodigoErro codigo, String detalhe,
			HttpServletRequest request) {
		return corpo(codigo, detalhe, request, List.of());
	}

	public static Map<String, Object> corpo(CodigoErro codigo, String detalhe,
			HttpServletRequest request, List<CampoErro> campos) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("type", TIPO_PADRAO);
		corpo.put("title", codigo.titulo());
		corpo.put("status", codigo.status().value());
		corpo.put("detail", detalhe);
		corpo.put("instance", request.getRequestURI());
		corpo.put("codigo", codigo.name());
		corpo.put("horario", Instant.now());
		if (!campos.isEmpty()) {
			corpo.put("campos", List.copyOf(campos));
		}
		return corpo;
	}

}
