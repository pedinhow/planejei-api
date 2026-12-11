package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP do catálogo da BNCC: listagem com filtros e busca por id.
 *
 * <p>A carga oficial da BNCC (V10) está no banco de teste; as asserções de
 * contagem filtram a etapa própria deste teste para não somar os 495
 * registros oficiais.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BnccControllerTest {

	private static final String ETAPA = "Etapa de Teste 6.3";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	private Disciplina portugues;
	private ObjetoConhecimento objetoDisciplina;
	private ObjetoConhecimento objetoComputacao;
	private Habilidade habilidadeDisciplina;
	private Habilidade habilidadeComputacao;

	@BeforeEach
	void setUp() {
		portugues = DadosTeste.portugues(entityManager);

		objetoDisciplina = DadosTeste.objeto(entityManager, portugues,
				TipoObjetoConhecimento.DISCIPLINA, ETAPA, "Objeto de Português");
		objetoDisciplina.setDescricao("Descrição do objeto de Português");
		objetoComputacao = DadosTeste.objeto(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, ETAPA, "Objeto de Computação");

		habilidadeDisciplina = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.DISCIPLINA, "EF63LP01", ETAPA);
		habilidadeDisciplina.setAnoInicial(1);
		habilidadeDisciplina.setAnoFinal(5);
		habilidadeComputacao = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "EF63CO01", ETAPA);
		habilidadeComputacao.setAnoInicial(1);
		habilidadeComputacao.setAnoFinal(9);
		habilidadeDisciplina.getObjetos().add(objetoDisciplina);
		habilidadeComputacao.getObjetos().add(objetoComputacao);

		entityManager.flush();
	}

	@Test
	void listarObjetosPorEtapaRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos").param("etapa", ETAPA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void listarObjetosSemFiltrosRetornaCargaCompleta() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(214)));
	}

	@Test
	void listarObjetosPorTipoEEtapaRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("tipo", "COMPUTACAO")
						.param("etapa", ETAPA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].nome").value("Objeto de Computação"))
				.andExpect(jsonPath("$[0].tipo").value("COMPUTACAO"));
	}

	@Test
	void listarObjetosPorDisciplinaRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("disciplinaId", portugues.getId().toString())
						.param("etapa", ETAPA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].nome").value("Objeto de Português"))
				.andExpect(jsonPath("$[0].disciplina.nome").value("Português"));
	}

	@Test
	void buscarObjetoPorIdRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos/{id}", objetoDisciplina.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Objeto de Português"))
				.andExpect(jsonPath("$.descricao").value("Descrição do objeto de Português"))
				.andExpect(jsonPath("$.etapa").value(ETAPA));
	}

	@Test
	void buscarObjetoInexistenteRetorna404() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos/{id}", UUID.randomUUID()))
				.andExpect(status().isNotFound());
	}

	@Test
	void listarHabilidadesPorEtapaRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades").param("etapa", ETAPA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void listarHabilidadesSemFiltrosRetornaCargaCompleta() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(495)));
	}

	@Test
	void listarHabilidadesPorTipoRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("tipo", "COMPUTACAO")
						.param("etapa", ETAPA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].codigo").value("EF63CO01"))
				.andExpect(jsonPath("$[0].tipo").value("COMPUTACAO"));
	}

	@Test
	void listarHabilidadesPorObjetoRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("objetoId", objetoDisciplina.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].codigo").value("EF63LP01"));
	}

	@Test
	void listarHabilidadesPorAnoRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("etapa", ETAPA)
						.param("ano", "7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].codigo").value("EF63CO01"));
	}

	@Test
	void listarObjetosPorAnoRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("etapa", ETAPA)
						.param("ano", "7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].nome").value("Objeto de Computação"));
	}

	@Test
	void anoInvalidoRetorna400() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades").param("ano", "0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
				.andExpect(jsonPath("$.detail").value(containsString("ano")));
		mockMvc.perform(get("/api/v1/bncc/objetos").param("ano", "10"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"));
	}

	@Test
	void anoNaoNumericoRetorna400() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades").param("ano", "sete"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"));
	}

	@Test
	void buscarHabilidadePorIdRetorna200() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades/{id}", habilidadeComputacao.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.codigo").value("EF63CO01"))
				.andExpect(jsonPath("$.descricao")
						.value(containsString("EF63CO01")))
				.andExpect(jsonPath("$.anoInicial").value(1))
				.andExpect(jsonPath("$.anoFinal").value(9));
	}

	@Test
	void buscarHabilidadeInexistenteRetorna404() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades/{id}", UUID.randomUUID()))
				.andExpect(status().isNotFound());
	}

	@Test
	void tipoInvalidoRetorna400() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos").param("tipo", "INVALIDO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(containsString("tipo")));
	}

}
