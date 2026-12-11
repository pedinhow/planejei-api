package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de disciplina: dado de referência, somente leitura.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DisciplinaControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Test
	void listarDisciplinasRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/disciplinas"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].nome", hasItem("Português")));
	}

	@Test
	void buscarDisciplinaPorIdRetorna200() throws Exception {
		Disciplina disciplina = DadosTeste.portugues(entityManager);

		mockMvc.perform(get("/api/v1/disciplinas/{id}", disciplina.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(disciplina.getId().toString()))
				.andExpect(jsonPath("$.nome").value("Português"))
				.andExpect(jsonPath("$.criadoEm").exists());
	}

	@Test
	void buscarDisciplinaInexistenteRetorna404() throws Exception {
		mockMvc.perform(get("/api/v1/disciplinas/{id}", UUID.randomUUID()))
				.andExpect(status().isNotFound());
	}

}
