package br.edu.ufersa.planejei;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CORS para o frontend web.
 *
 * <p>Verifica o preflight (OPTIONS), a resposta de uma origem não autorizada e
 * o cabeçalho em uma requisição real. A autenticação é por Bearer, então
 * {@code Access-Control-Allow-Credentials} não deve aparecer.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CorsTest {

	private static final String ORIGEM_PERMITIDA = "http://localhost:5173";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void preflightDeOrigemPermitidaRetornaCabecalhos() throws Exception {
		mockMvc.perform(options("/api/v1/planos")
						.header(HttpHeaders.ORIGIN, ORIGEM_PERMITIDA)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
						ORIGEM_PERMITIDA))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
						containsStringIgnoringCase("GET")))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
						containsStringIgnoringCase("authorization")))
				.andExpect(header().doesNotExist(
						HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
	}

	@Test
	void preflightDeOrigemNaoPermitidaEhRejeitado() throws Exception {
		mockMvc.perform(options("/api/v1/planos")
						.header(HttpHeaders.ORIGIN, "https://malicioso.example")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}

	@Test
	void requisicaoRealDeOrigemPermitidaRecebeCabecalho() throws Exception {
		mockMvc.perform(get("/api/v1/planos")
						.header(HttpHeaders.ORIGIN, ORIGEM_PERMITIDA))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
						ORIGEM_PERMITIDA));
	}

}
