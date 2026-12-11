package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.disciplina.repository.DisciplinaRepository;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.suporte.TesteComAutenticacao;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Integração da associação N:N turma ↔ disciplina criada na V17. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TurmaDisciplinaTest extends TesteComAutenticacao {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	@Autowired
	private PlanoDeAulaService planoDeAulaService;

	@Autowired
	private DisciplinaRepository disciplinaRepository;

	private Usuario professor;
	private Escola escola;
	private Disciplina portugues;
	private Disciplina matematica;
	private Disciplina historia;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "turma-disc-" + UUID.randomUUID() + "@planejei.local",
				"hash", null));
		escola = escolaService.criar(
				new DadosEscolaCommand("Escola V17", null, null, null),
				professor.getId());
		portugues = DadosTeste.portugues(entityManager);
		matematica = disciplinaRepository.findByNomeIgnoreCase("Matemática").orElseThrow();
		historia = disciplinaRepository.findByNomeIgnoreCase("História").orElseThrow();
	}

	@Test
	void criarTurmaComMultiplasDisciplinas() throws Exception {
		mockMvc.perform(post("/api/v1/escolas/{escolaId}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"6º A","anoSerie":"6º ano",
								 "disciplinaIds":["%s","%s"]}
								""".formatted(portugues.getId(), matematica.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.disciplinas.length()").value(2))
				.andExpect(jsonPath("$.disciplinas[0].nome").value("Matemática"))
				.andExpect(jsonPath("$.disciplinas[1].nome").value("Português"));
	}

	@Test
	void editarAssociacoesSubstituiAsAnteriores() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("6º B", "6º ano", escola.getId(),
						Set.of(portugues.getId(), matematica.getId())),
				professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"6º B","anoSerie":"6º ano",
								 "escolaId":"%s","disciplinaIds":["%s"]}
								""".formatted(escola.getId(), historia.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disciplinas.length()").value(1))
				.andExpect(jsonPath("$.disciplinas[0].nome").value("História"));

		mockMvc.perform(get("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disciplinas.length()").value(1));
	}

	@Test
	void turmaAntigaSemAssociacaoContinuaValida() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("Turma legada", "5º ano", escola.getId()),
				professor.getId());

		assertThat(turma.getDisciplinas()).isEmpty();

		mockMvc.perform(get("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disciplinas.length()").value(0));
	}

	@Test
	void planoMantemDisciplinaIndividualMesmoComTurmaMultidisciplinar() {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("6º C", "6º ano", escola.getId(),
						Set.of(portugues.getId(), matematica.getId())),
				professor.getId());

		PlanoDeAula plano = planoDeAulaService.criar(
				new DadosPlanoCommand("Plano de História", "Objetivo", "Metodologia",
						"Computador", "Texto", "BNCC", LocalDate.of(2026, 5, 10), 2,
						StatusPlanoDeAula.RASCUNHO, turma.getId(), historia.getId(), null,
						Set.of(), Set.of()),
				professor.getId());

		assertThat(plano.getDisciplina().getId()).isEqualTo(historia.getId());
		assertThat(turma.getDisciplinas()).hasSize(2);
	}

	@Test
	void disciplinaInexistenteRetorna404() throws Exception {
		mockMvc.perform(post("/api/v1/escolas/{escolaId}/turmas", escola.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"6º D","anoSerie":"6º ano",
								 "disciplinaIds":["%s"]}
								""".formatted(UUID.randomUUID())))
				.andExpect(status().isNotFound());
	}

	@Test
	void atualizarSemDisciplinaIdsPreservaAsAssociacoes() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("6º E", "6º ano", escola.getId(),
						Set.of(portugues.getId(), matematica.getId())),
				professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"6º E","anoSerie":"6º ano",
								 "escolaId":"%s"}
								""".formatted(escola.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disciplinas.length()").value(2));
	}

	@Test
	void atualizarComListaVaziaRemoveTodasAsAssociacoes() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("6º F", "6º ano", escola.getId(),
						Set.of(portugues.getId(), matematica.getId())),
				professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"6º F","anoSerie":"6º ano",
								 "escolaId":"%s","disciplinaIds":[]}
								""".formatted(escola.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disciplinas.length()").value(0));
	}

	@Test
	void atualizarComDisciplinasPreenchidasSubstituiAsAnteriores() throws Exception {
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("6º G", "6º ano", escola.getId(),
						Set.of(portugues.getId(), matematica.getId())),
				professor.getId());

		mockMvc.perform(put("/api/v1/turmas/{id}", turma.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome":"6º G","anoSerie":"6º ano",
								 "escolaId":"%s","disciplinaIds":["%s"]}
								""".formatted(escola.getId(), historia.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disciplinas.length()").value(1))
				.andExpect(jsonPath("$.disciplinas[0].nome").value("História"));
	}

}
