package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.disciplina.repository.DisciplinaRepository;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Filtros combinados do catálogo BNCC e associações objeto/habilidade.
 *
 * <p>As contagens esperadas vêm do próprio banco de teste, para que a prova
 * seja de integração entre a consulta JPQL e os dados oficiais carregados
 * pelas migrações V10/V13/V16 — não de um número copiado da documentação.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BnccFiltrosCombinadosTest {

	private static final String ETAPA = "Ensino Fundamental";
	private static final String EIXO = "Pensamento Computacional";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DisciplinaRepository disciplinaRepository;

	@Test
	void objetosPorDisciplinaEtapaEAnoNaoDuplicam() throws Exception {
		Disciplina portugues = DadosTeste.portugues(entityManager);
		int esperado = contarObjetos(portugues.getId(), ETAPA, 1, null, null);
		assertThat(esperado).isPositive();

		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("disciplinaId", portugues.getId().toString())
						.param("etapa", ETAPA)
						.param("ano", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(esperado))
				.andExpect(jsonPath("$[0].disciplinas.length()").value(1))
				.andExpect(jsonPath("$[0].disciplinas[0].id").value(portugues.getId().toString()))
				.andExpect(jsonPath("$[0].anoInicial").value(greaterThanOrEqualTo(1)));
	}

	@Test
	void objetosDeComputacaoComEixoEAnoPermanecemTransversais() throws Exception {
		int esperado = contarObjetos(null, ETAPA, 6, "COMPUTACAO", EIXO);
		assertThat(esperado).isPositive();

		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("tipo", "COMPUTACAO")
						.param("eixo", EIXO)
						.param("ano", "6"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(esperado))
				.andExpect(jsonPath("$[0].tipo").value("COMPUTACAO"))
				.andExpect(jsonPath("$[0].eixo").value(EIXO))
				.andExpect(jsonPath("$[0].disciplinas.length()").value(0))
				.andExpect(jsonPath("$[0].anoInicial").value(greaterThanOrEqualTo(1)));
	}

	@Test
	void todosOsNoveComponentesDoEnsinoFundamentalPossuemObjetos() throws Exception {
		assertThat(disciplinaRepository.findAll()).hasSize(9);
		for (Disciplina disciplina : disciplinaRepository.findAllByOrderByNomeAsc()) {
			mockMvc.perform(get("/api/v1/bncc/objetos")
							.param("disciplinaId", disciplina.getId().toString())
							.param("etapa", ETAPA))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.length()").value(
							greaterThanOrEqualTo(1)));
		}
	}

	@Test
	void habilidadeExpoeTodasAsDisciplinasAssociadasSemDuplicar() throws Exception {
		String etapaTeste = "EtapaMultidisciplinar";
		Disciplina matematica = disciplinaRepository.findByNomeIgnoreCase("Matemática")
				.orElseThrow();
		Disciplina portugues = DadosTeste.portugues(entityManager);

		ObjetoConhecimento objetoMatematica = DadosTeste.objeto(entityManager, matematica,
				TipoObjetoConhecimento.DISCIPLINA, etapaTeste, "Objeto Matemática único");
		ObjetoConhecimento objetoPortugues = DadosTeste.objeto(entityManager, portugues,
				TipoObjetoConhecimento.DISCIPLINA, etapaTeste, "Objeto Português único");
		Habilidade habilidade = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.DISCIPLINA, "TST-MULTI", etapaTeste);
		habilidade.setAnoInicial(2);
		habilidade.setAnoFinal(3);
		habilidade.getObjetos().add(objetoMatematica);
		habilidade.getObjetos().add(objetoPortugues);
		entityManager.flush();

		mockMvc.perform(get("/api/v1/bncc/habilidades/{id}", habilidade.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.codigo").value("TST-MULTI"))
				.andExpect(jsonPath("$.etapa").value(etapaTeste))
				.andExpect(jsonPath("$.anoInicial").value(2))
				.andExpect(jsonPath("$.anoFinal").value(3))
				.andExpect(jsonPath("$.disciplinas.length()").value(2))
				.andExpect(jsonPath("$.disciplina.nome").value("Matemática"));
	}

	@Test
	void objetoSemHabilidadeNaoInventaAno() throws Exception {
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "EtapaSemAno",
				"Objeto isolado " + java.util.UUID.randomUUID());
		entityManager.flush();

		mockMvc.perform(get("/api/v1/bncc/objetos/{id}", objeto.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.anoInicial").doesNotExist())
				.andExpect(jsonPath("$.anoFinal").doesNotExist())
				.andExpect(jsonPath("$.disciplinas.length()").value(0));
	}

	private int contarObjetos(java.util.UUID disciplinaId, String etapa, int ano,
			String tipo, String eixo) {
		String sql = """
				select count(*) from (
				  select distinct o.id
				  from objeto_conhecimento o
				  join habilidade_objeto_conhecimento vinculo
				    on vinculo.objeto_conhecimento_id = o.id
				  join habilidade h on h.id = vinculo.habilidade_id
				  where (cast(? as uuid) is null or o.disciplina_id = cast(? as uuid))
				    and (cast(? as text) is null or o.etapa = cast(? as text))
				    and ? between h.ano_inicial and h.ano_final
				    and (cast(? as text) is null or o.tipo = cast(? as text))
				    and (cast(? as text) is null or o.eixo = cast(? as text))
				) filtrados
				""";
		Long total = jdbcTemplate.queryForObject(sql, Long.class,
				disciplinaId, disciplinaId, etapa, etapa, ano, tipo, tipo, eixo, eixo);
		return total == null ? 0 : total.intValue();
	}

}
