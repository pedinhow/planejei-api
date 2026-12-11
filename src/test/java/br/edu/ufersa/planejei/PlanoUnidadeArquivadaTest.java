package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.dto.MaterialResumo;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.service.ArquivoMaterial;
import br.edu.ufersa.planejei.plano.service.AtividadeService;
import br.edu.ufersa.planejei.plano.service.MaterialApoioService;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;
import br.edu.ufersa.planejei.plano.service.command.DadosMaterialCommand;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.TurmaService;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RF005 — consistência do arquivamento de turma/escola com a escrita em planos.
 *
 * <p>Arquivar turma ou escola retira as turmas das listagens ativas e preserva
 * planos, atividades e materiais. Consultas e downloads continuam disponíveis;
 * apenas a escrita é bloqueada.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlanoUnidadeArquivadaTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EscolaService escolaService;

	@Autowired
	private TurmaService turmaService;

	@Autowired
	private PlanoDeAulaService planoService;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private MaterialApoioService materialService;

	private Usuario professor;
	private Escola escola;
	private Turma turma;
	private PlanoDeAula plano;
	private Disciplina portugues;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "unidade-arq-" + UUID.randomUUID() + "@planejei.local",
				"hash", null));
		portugues = DadosTeste.portugues(entityManager);
		escola = DadosTeste.escola(entityManager, professor);
		turma = DadosTeste.turma(entityManager, escola);
		plano = DadosTeste.plano(entityManager, professor, turma, portugues,
				LocalDate.of(2026, 5, 10));
	}

	@Test
	void edicaoDoPlanoComTurmaArquivadaEhRejeitada() {
		turmaService.arquivar(turma.getId(), professor.getId());

		assertThatThrownBy(() -> planoService.atualizar(plano.getId(), comando(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void edicaoDoPlanoComEscolaArquivadaEhRejeitada() {
		escolaService.arquivar(escola.getId(), professor.getId());

		assertThatThrownBy(() -> planoService.atualizar(plano.getId(), comando(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void mudarPlanoParaTurmaArquivadaEhRejeitado() {
		Escola outraEscola = DadosTeste.escola(entityManager, professor);
		Turma outraTurma = DadosTeste.turma(entityManager, outraEscola);
		turmaService.arquivar(outraTurma.getId(), professor.getId());

		DadosPlanoCommand paraTurmaArquivada = new DadosPlanoCommand(
				"Plano", "Objetivo", "Metodologia", null, null, null,
				LocalDate.of(2026, 5, 10), 2, null, outraTurma.getId(),
				portugues.getId(), null, Set.of(), Set.of());

		assertThatThrownBy(() -> planoService.atualizar(
				plano.getId(), paraTurmaArquivada, professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void escritasDeAtividadeComTurmaArquivadaSaoRejeitadas() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade inicial", false, null), professor.getId());
		turmaService.arquivar(turma.getId(), professor.getId());

		assertThatThrownBy(() -> atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Nova", false, null), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
		assertThatThrownBy(() -> atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Editada", false, null), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
		assertThatThrownBy(() -> atividadeService.remover(atividade.getId(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void escritasDeAtividadeComEscolaArquivadaSaoRejeitadas() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade inicial", false, null), professor.getId());
		escolaService.arquivar(escola.getId(), professor.getId());

		assertThatThrownBy(() -> atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Nova", false, null), professor.getId()))
				.isInstanceOf(ConflitoException.class);
		assertThatThrownBy(() -> atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Editada", false, null), professor.getId()))
				.isInstanceOf(ConflitoException.class);
		assertThatThrownBy(() -> atividadeService.remover(atividade.getId(), professor.getId()))
				.isInstanceOf(ConflitoException.class);
	}

	@Test
	void uploadERemocaoDeMaterialComTurmaArquivadaSaoRejeitados() {
		MaterialApoio material = materialService.adicionar(plano.getId(), material(), professor.getId());
		turmaService.arquivar(turma.getId(), professor.getId());

		assertThatThrownBy(() -> materialService.adicionar(
				plano.getId(), material(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
		assertThatThrownBy(() -> materialService.remover(
				plano.getId(), material.getId(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("arquivada");
	}

	@Test
	void uploadERemocaoDeMaterialComEscolaArquivadaSaoRejeitados() {
		MaterialApoio material = materialService.adicionar(plano.getId(), material(), professor.getId());
		escolaService.arquivar(escola.getId(), professor.getId());

		assertThatThrownBy(() -> materialService.adicionar(
				plano.getId(), material(), professor.getId()))
				.isInstanceOf(ConflitoException.class);
		assertThatThrownBy(() -> materialService.remover(
				plano.getId(), material.getId(), professor.getId()))
				.isInstanceOf(ConflitoException.class);
	}

	@Test
	void consultaEDownloadContinuamComUnidadeArquivada() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade preservada", false, null), professor.getId());
		MaterialApoio material = materialService.adicionar(plano.getId(), material(), professor.getId());
		turmaService.arquivar(turma.getId(), professor.getId());

		assertThat(planoService.buscar(plano.getId(), professor.getId()).getTitulo())
				.isEqualTo(plano.getTitulo());
		assertThat(atividadeService.listar(plano.getId(), professor.getId()))
				.extracting(Atividade::getId).contains(atividade.getId());
		assertThat(atividadeService.buscarResposta(atividade.getId(), professor.getId()))
				.isNotNull();
		assertThat(materialService.listarRespostas(plano.getId(), professor.getId()))
				.extracting(MaterialResumo::id).contains(material.getId());

		ArquivoMaterial arquivo = materialService.baixar(
				plano.getId(), material.getId(), professor.getId());
		assertThat(arquivo.material().getId()).isEqualTo(material.getId());
		assertThat(arquivo.conteudo()).isNotNull();
	}

	@Test
	void escritasContinuamFuncionandoComUnidadeAtiva() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade", false, null), professor.getId());
		MaterialApoio material = materialService.adicionar(plano.getId(), material(), professor.getId());

		PlanoDeAula atualizado = planoService.atualizar(
				plano.getId(), comando(), professor.getId());
		Atividade atividadeAtualizada = atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Atividade editada", true, null), professor.getId());

		assertThat(atualizado.getTitulo()).isEqualTo("Aula de teste");
		assertThat(atividadeAtualizada.getDescricao()).isEqualTo("Atividade editada");
		assertThat(materialService.baixar(plano.getId(), material.getId(), professor.getId()))
				.isNotNull();

		atividadeService.remover(atividade.getId(), professor.getId());
		materialService.remover(plano.getId(), material.getId(), professor.getId());
	}

	@Test
	void regrasDoPlanoIndividualmenteArquivadoContinuam() {
		Atividade atividade = atividadeService.adicionar(plano.getId(),
				new DadosAtividadeCommand("Atividade", false, null), professor.getId());
		MaterialApoio material = materialService.adicionar(plano.getId(), material(), professor.getId());
		planoService.arquivar(plano.getId(), professor.getId());

		assertThatThrownBy(() -> planoService.atualizar(plano.getId(), comando(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("Plano arquivado");
		assertThatThrownBy(() -> atividadeService.atualizar(atividade.getId(),
				new DadosAtividadeCommand("Editada", false, null), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("Plano arquivado");
		assertThatThrownBy(() -> materialService.remover(
				plano.getId(), material.getId(), professor.getId()))
				.isInstanceOf(ConflitoException.class)
				.hasMessageContaining("Plano arquivado");
		assertThat(materialService.baixar(plano.getId(), material.getId(), professor.getId()))
				.isNotNull();
	}

	private DadosPlanoCommand comando() {
		return new DadosPlanoCommand(
				"Aula de teste", "Objetivo", "Metodologia", null, null, null,
				LocalDate.of(2026, 5, 10), 2, null, turma.getId(), portugues.getId(),
				null, Set.of(), Set.of());
	}

	private DadosMaterialCommand material() {
		return new DadosMaterialCommand("material.txt", "text/plain", 3,
				new ByteArrayInputStream(new byte[]{1, 2, 3}));
	}

}
