package br.edu.ufersa.planejei.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de fatia web: sobe apenas o contexto MVC (sem banco, sem serviços).
 *
 * <p>No Spring Boot 4, {@code @WebMvcTest} mudou para o pacote
 * {@code org.springframework.boot.webmvc.test.autoconfigure}.</p>
 */
@WebMvcTest(StatusController.class)
class StatusControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void deveRetornarStatusDaAplicacao() throws Exception {
		mockMvc.perform(get("/api/v1/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.aplicacao").value("planejei-backend"))
				.andExpect(jsonPath("$.versao").value("0.1.0"))
				.andExpect(jsonPath("$.horario").exists());
	}

}
