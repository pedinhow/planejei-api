package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.disciplina.repository.DisciplinaRepository;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Filtros BNCC e exposição seletiva de componentes curriculares.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RbccFiltrosEComponentesTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private DisciplinaRepository disciplinaRepository;

	@Autowired
	private UsuarioService usuarioService;

	private Usuario professor;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "bncc-" + UUID.randomUUID() + "@planejei.local",
				"hash", null));
	}

	@Test
	void listarTodasAsDisciplinas() throws Exception {
		mockMvc.perform(get("/api/v1/disciplinas"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(9))
				.andExpect(jsonPath("$[?(@.nome=='Português')]").exists())
				.andExpect(jsonPath("$[?(@.nome=='Matemática')]").exists())
				.andExpect(jsonPath("$[?(@.selecionavel==true)]").exists())
				.andExpect(jsonPath("$[?(@.selecionavel==false)]").doesNotExist());

		assertThat(disciplinaRepository.findAllByOrderByNomeAsc()).hasSize(9);
		assertThat(disciplinaRepository.findAllBySelecionavelTrueOrderByNomeAsc()).hasSize(9);
	}

	@Test
	void filtrarObjetosPorEixoDeComputacao() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("tipo", "COMPUTACAO")
						.param("eixo", "Pensamento Computacional"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(27))
				.andExpect(jsonPath("$[0].eixo").value("Pensamento Computacional"));
	}

	@Test
	void filtrarHabilidadesPorEixoDeComputacao() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("tipo", "COMPUTACAO")
						.param("eixo", "Mundo Digital")
						.param("etapa", "Ensino Fundamental"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(27));
	}

	@Test
	void filtrarPorComponenteCurricularArmazenado() throws Exception {
		Disciplina matematica = disciplinaRepository.findByNomeIgnoreCase("Matemática")
				.orElseThrow();

		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("disciplinaId", matematica.getId().toString())
						.param("etapa", "Ensino Fundamental"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(247));

		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("disciplinaId", matematica.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(206));
	}

	@Test
	void filtrarObjetosPorEtapaEducacaoInfantil() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("etapa", "Educação Infantil")
						.param("tipo", "COMPUTACAO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(11))
				.andExpect(jsonPath("$[0].codigo", containsString("EI")));
	}

	@Test
	void objetoExpõeHierarquiaPai() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/objetos")
						.param("tipo", "COMPUTACAO")
						.param("eixo", "Cultura Digital"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].paiId").exists());
	}

	@Test
	void possivelCriarPlanoComOutroComponenteDoEf() throws Exception {
		Disciplina matematica = disciplinaRepository.findByNomeIgnoreCase("Matemática")
				.orElseThrow();
		var escola = br.edu.ufersa.planejei.suporte.DadosTeste.escola(entityManager, professor);
		var turma = br.edu.ufersa.planejei.suporte.DadosTeste.turma(entityManager, escola);
		entityManager.flush();

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{"titulo":"Plano inválido","dataExecucao":"2026-05-10",
								 "disciplinaId":"%s","turmaId":"%s",
								 "objetosConhecimentoIds":[],"habilidadesIds":[]}
								""".formatted(matematica.getId(), turma.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.disciplina.nome").value("Matemática"));
	}

}
