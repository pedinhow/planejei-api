package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de plano de aula: criação com BNCC, detalhe autocontido,
 * listagem resumida, filtros, atualização, arquivamento e isolamento.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlanoControllerTest extends TesteComAutenticacao {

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
	private BimestreService bimestreService;

	private Usuario professor;
	private Usuario outroProfessor;
	private Turma turma;
	private Disciplina disciplina;
	private ObjetoConhecimento objeto;
	private br.edu.ufersa.planejei.bncc.entity.Habilidade habilidade;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();

		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null),
				professor.getId());
		turma = turmaService.criar(
				new DadosTurmaCommand("A", "5º ano", escola.getId()),
				professor.getId());

		disciplina = DadosTeste.portugues(entityManager);
		objeto = DadosTeste.objeto(entityManager, disciplina,
				TipoObjetoConhecimento.DISCIPLINA,
				"Ensino Fundamental - Anos Iniciais", "Leitura compartilhada");
		habilidade = DadosTeste.habilidade(entityManager, TipoObjetoConhecimento.DISCIPLINA,
				"TST15LP01", "Ensino Fundamental - Anos Iniciais");
		entityManager.flush();
	}

	@Test
	void listarSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/planos"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void criarPlanoRetorna201ComDetalheAutocontido() throws Exception {
		mockMvc.perform(post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlano("Plano de leitura", "2026-03-10", "\"RASCUNHO\"")))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/planos/")))
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.titulo").value("Plano de leitura"))
				.andExpect(jsonPath("$.status").value("RASCUNHO"))
				.andExpect(jsonPath("$.turma.id").value(turma.getId().toString()))
				.andExpect(jsonPath("$.turma.escola.nome").value("Escola Central"))
				.andExpect(jsonPath("$.disciplina.nome").value("Português"))
				.andExpect(jsonPath("$.objetosConhecimento.length()").value(1))
				.andExpect(jsonPath("$.objetosConhecimento[0].nome")
						.value("Leitura compartilhada"))
				.andExpect(jsonPath("$.habilidades.length()").value(1))
				.andExpect(jsonPath("$.habilidades[0].codigo").value("TST15LP01"))
				.andExpect(jsonPath("$.usuarioId").doesNotExist());
	}

	@Test
	void criarPlanoConcluidoNaCriacaoMantemStatus() throws Exception {
		mockMvc.perform(post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlano("Concluído na criação", "2026-03-10",
								"\"CONCLUIDO\"")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("CONCLUIDO"));
	}

	@Test
	void atualizarPlanoConcluidoParaRascunhoPreservaConteudo() throws Exception {
		PlanoDeAula plano = criarPlano("Concluído", LocalDate.of(2026, 3, 10),
				StatusPlanoDeAula.CONCLUIDO);

		mockMvc.perform(put("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlano("Ajuste em rascunho", "2026-03-12",
								"\"RASCUNHO\"")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RASCUNHO"))
				.andExpect(jsonPath("$.objetivo").value("Objetivo"))
				.andExpect(jsonPath("$.objetosConhecimento.length()").value(1))
				.andExpect(jsonPath("$.habilidades.length()").value(1));
	}

	@Test
	void listarPlanosOmitindoBncc() throws Exception {
		criarPlano("Plano A", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos").header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Plano A"))
				.andExpect(jsonPath("$.content[0].turma.escola.nome").value("Escola Central"))
				.andExpect(jsonPath("$.content[0].objetosConhecimento").doesNotExist())
				.andExpect(jsonPath("$.content[0].habilidades").doesNotExist());
	}

	@Test
	void filtrarPlanosPorStatus() throws Exception {
		criarPlano("Rascunho", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		criarPlano("Concluído", LocalDate.of(2026, 3, 11), StatusPlanoDeAula.CONCLUIDO);

		mockMvc.perform(get("/api/v1/planos")
						.param("status", "CONCLUIDO")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Concluído"));
	}

	@Test
	void filtrarPlanosPorBuscaTextual() throws Exception {
		criarPlano("Plano Alfa", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		criarPlano("Plano Beta", LocalDate.of(2026, 3, 11), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos")
						.param("q", "alfa")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Plano Alfa"));
	}

	@Test
	void filtrarPlanosPorBuscaCombinaComStatus() throws Exception {
		criarPlano("Tema comum A", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		criarPlano("Tema comum B", LocalDate.of(2026, 3, 11), StatusPlanoDeAula.CONCLUIDO);

		mockMvc.perform(get("/api/v1/planos")
						.param("q", "tema comum")
						.param("status", "CONCLUIDO")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Tema comum B"));
	}

	@Test
	void filtrarPlanosPorBuscaRespeitaPaginacaoEContagem() throws Exception {
		criarPlano("Plano paginado um", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		criarPlano("Plano paginado dois", LocalDate.of(2026, 3, 11), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos")
						.param("q", "paginado")
						.param("size", "1")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.content.length()").value(1));
	}

	@Test
	void filtrarPlanosPorBuscaDeTurmaEscolaOuDisciplina() throws Exception {
		criarPlano("Aula de leitura", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos")
						.param("q", "escola central")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/api/v1/planos")
						.param("q", "português")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void buscarPlanoDeOutroProfessorRetorna404() throws Exception {
		PlanoDeAula plano = criarPlano(
				"Plano A", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void atualizarPlanoRetorna200() throws Exception {
		PlanoDeAula plano = criarPlano(
				"Plano A", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(put("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlano("Plano B", "2026-03-12", "\"CONCLUIDO\"")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Plano B"))
				.andExpect(jsonPath("$.status").value("CONCLUIDO"));
	}

	@Test
	void arquivarPlanoRetorna200() throws Exception {
		PlanoDeAula plano = criarPlano(
				"Plano A", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(post("/api/v1/planos/{id}/arquivar", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ARQUIVADO"));
	}

	@Test
	void excluirPlanoRetorna204EPlanoDesaparece() throws Exception {
		PlanoDeAula plano = criarPlano(
				"Plano a excluir", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(delete("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void excluirPlanoDeOutroProfessorRetorna404() throws Exception {
		PlanoDeAula plano = criarPlano(
				"Plano alheio", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(delete("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void criarPlanoSemTituloRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[*].campo", hasItem("titulo")));
	}

	@Test
	void criarPlanoComObjetoNuloRetorna400() throws Exception {
		mockMvc.perform(post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlanoComListaNula("objetosConhecimentoIds")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail")
						.value(containsString("objetosConhecimentoIds")));
	}

	@Test
	void criarPlanoComHabilidadeNulaRetorna400() throws Exception {
		mockMvc.perform(post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlanoComListaNula("habilidadesIds")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("REGRA_DE_NEGOCIO"))
				.andExpect(jsonPath("$.detail")
						.value(containsString("habilidadesIds")));
	}

	@Test
	void criarPlanoComObjetoDeOutraDisciplinaRetorna400() throws Exception {
		Disciplina outra = new Disciplina();
		outra.setNome("Matemática - " + java.util.UUID.randomUUID());
		outra.setSelecionavel(true);
		entityManager.persist(outra);
		ObjetoConhecimento objetoOutra = DadosTeste.objeto(entityManager, outra,
				TipoObjetoConhecimento.DISCIPLINA,
				"Ensino Fundamental - Anos Iniciais", "Números naturais");
		entityManager.flush();

		mockMvc.perform(post("/api/v1/planos")
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content(corpoPlanoComObjeto(
								"Plano com objeto de outra disciplina",
								"2026-03-10",
								objetoOutra.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail")
						.value(containsString("não pertence à disciplina")));
	}

	@Test
	void detalheDoPlanoIncluiAtividades() throws Exception {
		PlanoDeAula plano = criarPlano(
				"Plano com atividade", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		DadosTeste.atividade(entityManager, plano, "Debate em grupo", true, false);
		entityManager.flush();
		entityManager.clear();

		mockMvc.perform(get("/api/v1/planos/{id}", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.atividades.length()").value(1))
				.andExpect(jsonPath("$.atividades[0].descricao").value("Debate em grupo"))
				.andExpect(jsonPath("$.atividades[0].avaliativa").value(true))
				.andExpect(jsonPath("$.atividades[0].sugerida").value(false))
				.andExpect(jsonPath("$.atividades[0].planoId")
						.value(plano.getId().toString()));
	}

	@Test
	void filtrarPlanosPorTurma() throws Exception {
		criarPlano("Da turma A", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		Turma outra = turmaService.criar(new DadosTurmaCommand(
				"B", "6º ano", turma.getEscola().getId()), professor.getId());
		criarPlanoNaTurma("Da turma B", LocalDate.of(2026, 3, 11), outra);

		mockMvc.perform(get("/api/v1/planos")
						.param("turmaId", turma.getId().toString())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Da turma A"));
	}

	@Test
	void filtrarPlanosPorEscola() throws Exception {
		criarPlano("Da escola central", LocalDate.of(2026, 3, 10),
				StatusPlanoDeAula.RASCUNHO);
		Escola outraEscola = escolaService.criar(
				new DadosEscolaCommand("Escola Norte", null, null, null),
				professor.getId());
		Turma outraTurma = turmaService.criar(new DadosTurmaCommand(
				"C", "7º ano", outraEscola.getId()), professor.getId());
		criarPlanoNaTurma("Da escola norte", LocalDate.of(2026, 3, 11), outraTurma);

		mockMvc.perform(get("/api/v1/planos")
						.param("escolaId", turma.getEscola().getId().toString())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Da escola central"));
	}

	@Test
	void filtrarPlanosPorBimestre() throws Exception {
		Bimestre bimestre = bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());
		criarPlano("Dentro do bimestre", LocalDate.of(2026, 3, 10),
				StatusPlanoDeAula.RASCUNHO);
		criarPlano("Fora do bimestre", LocalDate.of(2026, 6, 1),
				StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos")
						.param("bimestreId", bimestre.getId().toString())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Dentro do bimestre"));
	}

	@Test
	void filtrarPlanosPorIntervaloDeDatas() throws Exception {
		criarPlano("Março", LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		criarPlano("Junho", LocalDate.of(2026, 6, 1), StatusPlanoDeAula.RASCUNHO);

		mockMvc.perform(get("/api/v1/planos")
						.param("dataInicio", "2026-03-01")
						.param("dataFim", "2026-03-31")
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].titulo").value("Março"));
	}

	private PlanoDeAula criarPlanoNaTurma(String titulo, LocalDate data, Turma turma) {
		return planoDeAulaService.criar(new DadosPlanoCommand(
				titulo, "Objetivo", "Metodologia", "Computador", "Texto", "BNCC",
				data, 2, StatusPlanoDeAula.RASCUNHO, turma.getId(), disciplina.getId(), null,
				Set.of(objeto.getId()), Set.of(habilidade.getId())),
				professor.getId());
	}

	private PlanoDeAula criarPlano(String titulo, LocalDate data, StatusPlanoDeAula status) {
		return planoDeAulaService.criar(new DadosPlanoCommand(
				titulo, "Objetivo", "Metodologia", "Computador", "Texto", "BNCC",
				data, 2, status, turma.getId(), disciplina.getId(), null,
				Set.of(objeto.getId()), Set.of(habilidade.getId())),
				professor.getId());
	}

	private String corpoPlano(String titulo, String data, String statusJson) {
		return corpoPlanoComObjeto(titulo, data, objeto.getId(), statusJson);
	}

	private String corpoPlanoComListaNula(String campo) {
		String objetos = "objetosConhecimentoIds".equals(campo)
				? "[null]"
				: "[\"" + objeto.getId() + "\"]";
		String habilidades = "habilidadesIds".equals(campo)
				? "[null]"
				: "[\"" + habilidade.getId() + "\"]";
		return """
				{"titulo":"Plano com id nulo","dataExecucao":"2026-03-10",
				 "turmaId":"%s","disciplinaId":"%s",
				 "objetosConhecimentoIds":%s,"habilidadesIds":%s}
				""".formatted(turma.getId(), disciplina.getId(), objetos, habilidades);
	}

	private String corpoPlanoComObjeto(String titulo, String data, UUID objetoId) {
		return corpoPlanoComObjeto(titulo, data, objetoId, "\"RASCUNHO\"");
	}

	private String corpoPlanoComObjeto(String titulo, String data, UUID objetoId,
			String statusJson) {
		return """
				{"titulo":"%s","objetivo":"Objetivo","metodologia":"Metodologia",
				 "recursosTecnologicos":"Computador","materiaisDidaticos":"Texto",
				 "referencias":"BNCC","dataExecucao":"%s","duracaoHorasAula":2,
				 "status":%s,"turmaId":"%s","disciplinaId":"%s",
				 "objetosConhecimentoIds":["%s"],"habilidadesIds":["%s"]}
				""".formatted(titulo, data, statusJson, turma.getId(), disciplina.getId(),
				objetoId, habilidade.getId());
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

}
