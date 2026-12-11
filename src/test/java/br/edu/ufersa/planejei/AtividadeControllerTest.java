package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.service.AtividadeService;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;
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

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de atividade: criaÃ§Ã£o aninhada ao plano, listagem, busca,
 * atualizaÃ§Ã£o, remoÃ§Ã£o e bloqueio de plano arquivado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AtividadeControllerTest extends TesteComAutenticacao {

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
	private AtividadeService atividadeService;

	private Usuario professor;
	private Usuario outroProfessor;
	private PlanoDeAula plano;

	@BeforeEach
	void setUp() {
		professor = novoUsuario();
		outroProfessor = novoUsuario();

		Escola escola = escolaService.criar(
				new DadosEscolaCommand("Escola Central", null, null, null),
				professor.getId());
		Turma turma = turmaService.criar(
				new DadosTurmaCommand("A", "5Âº ano", escola.getId()),
				professor.getId());

		plano = planoDeAulaService.criar(new DadosPlanoCommand(
				"Plano de leitura", null, null, null, null, null,
				LocalDate.of(2026, 3, 10), null, null,
				turma.getId(), DadosTeste.portugues(entityManager).getId(), null,
				Set.of(), Set.of()),
				professor.getId());
	}

	@Test
	void listarSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/v1/planos/{planoId}/atividades", plano.getId()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void criarAtividadeRetorna201() throws Exception {
		mockMvc.perform(post("/api/v1/planos/{planoId}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"ResoluÃ§Ã£o de exercÃ­cios","avaliativa":true,"sugerida":false}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/atividades/")))
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.planoId").value(plano.getId().toString()))
				.andExpect(jsonPath("$.descricao").value("ResoluÃ§Ã£o de exercÃ­cios"))
				.andExpect(jsonPath("$.avaliativa").value(true))
				.andExpect(jsonPath("$.sugerida").value(false));
	}

	@Test
	void listarAtividadesRetorna200() throws Exception {
		atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade A", false, null), professor.getId());
		atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade B", true, null), professor.getId());

		mockMvc.perform(get("/api/v1/planos/{planoId}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[*].descricao",
						containsInAnyOrder("Atividade A", "Atividade B")));
	}

	@Test
	void buscarAtividadeRetorna200() throws Exception {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade A", false, null), professor.getId());

		mockMvc.perform(get("/api/v1/atividades/{id}", atividade.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.descricao").value("Atividade A"));
	}

	@Test
	void atualizarAtividadeRetorna200() throws Exception {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade A", false, null), professor.getId());

		mockMvc.perform(put("/api/v1/atividades/{id}", atividade.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"Atividade revisada","avaliativa":true,"sugerida":false}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.descricao").value("Atividade revisada"))
				.andExpect(jsonPath("$.avaliativa").value(true));
	}

	@Test
	void removerAtividadeRetorna204() throws Exception {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade A", false, null), professor.getId());

		mockMvc.perform(delete("/api/v1/atividades/{id}", atividade.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/atividades/{id}", atividade.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor)))
				.andExpect(status().isNotFound());
	}

	@Test
	void adicionarAtividadeEmPlanoArquivadoRetorna409() throws Exception {
		planoDeAulaService.arquivar(plano.getId(), professor.getId());

		mockMvc.perform(post("/api/v1/planos/{planoId}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"Atividade A","avaliativa":false,"sugerida":false}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(containsString("arquivado")));
	}

	@Test
	void adicionarAtividadeDeOutroProfessorRetorna404() throws Exception {
		mockMvc.perform(post("/api/v1/planos/{planoId}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(outroProfessor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"descricao":"Atividade A","avaliativa":false,"sugerida":false}
								"""))
				.andExpect(status().isNotFound());
	}

	@Test
	void criarAtividadeSemDescricaoRetorna400ComCampo() throws Exception {
		mockMvc.perform(post("/api/v1/planos/{planoId}/atividades", plano.getId())
						.header(HttpHeaders.AUTHORIZATION, token(professor))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"avaliativa":false,"sugerida":false}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("descricao"));
	}

	private Usuario novoUsuario() {
		return usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor de Teste",
				"prof-" + UUID.randomUUID() + "@planejei.local",
				"hash-de-teste",
				null));
	}

}

