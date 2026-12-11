package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.AtividadeRepository;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaSpecifications;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testa as consultas do plano de aula: isolamento por dono, filtros
 * combináveis, paginação, atividades/materiais e auditoria.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositorioPlanoDeAulaTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private PlanoDeAulaRepository planoRepository;

	@Autowired
	private AtividadeRepository atividadeRepository;

	@Autowired
	private MaterialApoioRepository materialRepository;

	@Autowired
	private LogAuditoriaRepository logRepository;

	private Usuario professor;
	private Usuario outroProfessor;
	private Escola escolaUm;
	private Escola escolaDois;
	private Turma turmaUm;
	private Turma turmaDois;
	private Turma turmaTres;
	private Disciplina portugues;
	private Bimestre primeiroBimestre;

	private PlanoDeAula planoMarco;
	private PlanoDeAula planoAbril;
	private PlanoDeAula planoMaio;
	private PlanoDeAula planoDeOutroProfessor;

	@BeforeEach
	void setUp() {
		professor = DadosTeste.usuario(entityManager);
		outroProfessor = DadosTeste.usuario(entityManager);

		escolaUm = DadosTeste.escola(entityManager, professor, "Escola Um");
		escolaDois = DadosTeste.escola(entityManager, professor, "Escola Dois");

		turmaUm = DadosTeste.turma(entityManager, escolaUm, "A", "5º ano");
		turmaDois = DadosTeste.turma(entityManager, escolaUm, "B", "6º ano");
		turmaTres = DadosTeste.turma(entityManager, escolaDois, "C", "7º ano");

		portugues = DadosTeste.portugues(entityManager);
		primeiroBimestre = DadosTeste.bimestre(entityManager, professor, "1º bimestre",
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30));

		planoMarco = DadosTeste.plano(entityManager, professor, turmaUm, portugues,
				LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);
		planoMarco.setBimestre(primeiroBimestre);

		planoAbril = DadosTeste.plano(entityManager, professor, turmaDois, portugues,
				LocalDate.of(2026, 4, 20), StatusPlanoDeAula.CONCLUIDO);
		planoAbril.setBimestre(primeiroBimestre);

		planoMaio = DadosTeste.plano(entityManager, professor, turmaTres, portugues,
				LocalDate.of(2026, 5, 5), StatusPlanoDeAula.ARQUIVADO);

		planoDeOutroProfessor = DadosTeste.plano(entityManager, outroProfessor, turmaUm, portugues,
				LocalDate.of(2026, 3, 10), StatusPlanoDeAula.RASCUNHO);

		entityManager.flush();
	}

	@Test
	void deveBuscarPlanoPorIdEDono() {
		assertThat(planoRepository.findByIdAndUsuarioId(planoMarco.getId(), professor.getId()))
				.contains(planoMarco);
		assertThat(planoRepository.findByIdAndUsuarioId(planoMarco.getId(), outroProfessor.getId()))
				.isEmpty();
		assertThat(planoRepository.existsByIdAndUsuarioId(planoMarco.getId(), professor.getId()))
				.isTrue();
		assertThat(planoRepository.existsByIdAndUsuarioId(planoMarco.getId(), UUID.randomUUID()))
				.isFalse();
	}

	@Test
	void deveListarPlanosDoProfessorPorDataDesc() {
		assertThat(planoRepository.findByUsuarioIdOrderByDataExecucaoDesc(professor.getId()))
				.containsExactly(planoMaio, planoAbril, planoMarco);
		assertThat(planoRepository.findByUsuarioIdOrderByDataExecucaoDesc(outroProfessor.getId()))
				.containsExactly(planoDeOutroProfessor);
		assertThat(planoRepository.countByUsuarioId(professor.getId())).isEqualTo(3);
		assertThat(planoRepository.countByUsuarioId(outroProfessor.getId())).isEqualTo(1);
	}

	@Test
	void deveFiltrarPorIntervaloDeData() {
		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(
						LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30)))))
				.containsExactlyInAnyOrder(planoMarco, planoAbril);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(
						LocalDate.of(2026, 4, 1), null))))
				.containsExactlyInAnyOrder(planoAbril, planoMaio);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(
						null, LocalDate.of(2026, 3, 31)))))
				.containsExactly(planoMarco);
	}

	@Test
	void deveFiltrarPorTurmaEscolaBimestreEStatus() {
		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daTurma(turmaUm.getId()))))
				.containsExactly(planoMarco);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daEscola(escolaUm.getId()))))
				.containsExactlyInAnyOrder(planoMarco, planoAbril);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daEscola(escolaDois.getId()))))
				.containsExactly(planoMaio);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.doBimestre(primeiroBimestre.getId()))))
				.containsExactlyInAnyOrder(planoMarco, planoAbril);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comStatus(StatusPlanoDeAula.CONCLUIDO))))
				.containsExactly(planoAbril);
	}

	@Test
	void deveCombinarFiltrosEInexistentes() {
		Specification<PlanoDeAula> spec = PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daEscola(escolaUm.getId()))
				.and(PlanoDeAulaSpecifications.comStatus(StatusPlanoDeAula.CONCLUIDO))
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(
						LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30)));

		assertThat(planos(spec)).containsExactly(planoAbril);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daEscola(UUID.randomUUID()))))
				.isEmpty();
	}

	@Test
	void deveIgnorarFiltrosNulosNaComposicao() {
		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comStatus(null))
				.and(PlanoDeAulaSpecifications.daTurma(null))
				.and(PlanoDeAulaSpecifications.doBimestre(null))
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(null, null))))
				.containsExactlyInAnyOrder(planoMarco, planoAbril, planoMaio);
	}

	@Test
	void devePaginarPlanosDoProfessor() {
		PageRequest primeiraPagina = PageRequest.of(0, 2,
				Sort.by(Sort.Direction.DESC, "dataExecucao"));
		Page<PlanoDeAula> pagina = planoRepository.findAll(
				PlanoDeAulaSpecifications.doUsuario(professor.getId()), primeiraPagina);

		assertThat(pagina.getTotalElements()).isEqualTo(3);
		assertThat(pagina.getTotalPages()).isEqualTo(2);
		assertThat(pagina.getContent()).containsExactly(planoMaio, planoAbril);

		Page<PlanoDeAula> segundaPagina = planoRepository.findAll(
				PlanoDeAulaSpecifications.doUsuario(professor.getId()),
				PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "dataExecucao")));

		assertThat(segundaPagina.getContent()).containsExactly(planoMarco);
	}

	@Test
	void deveListarAtividadesEMateriaisDoPlano() {
		Atividade avaliativa = DadosTeste.atividade(entityManager, planoMarco,
				"Prova diagnóstica", true, false);
		Atividade sugerida = DadosTeste.atividade(entityManager, planoMarco,
				"Jogo de palavras", false, true);
		MaterialApoio materialUm = DadosTeste.material(entityManager, planoMarco, "texto.pdf");
		MaterialApoio materialDois = DadosTeste.material(entityManager, planoMarco, "imagem.png");
		entityManager.flush();

		assertThat(atividadeRepository.findByPlanoDeAulaIdOrderByCriadoEmAsc(planoMarco.getId()))
				.containsExactlyInAnyOrder(avaliativa, sugerida);
		assertThat(atividadeRepository.countByPlanoDeAulaId(planoMarco.getId())).isEqualTo(2);
		assertThat(materialRepository.findByPlanoDeAulaIdOrderByCriadoEmAsc(planoMarco.getId()))
				.containsExactlyInAnyOrder(materialUm, materialDois);
		assertThat(materialRepository.countByPlanoDeAulaId(planoMarco.getId())).isEqualTo(2);

		atividadeRepository.deleteByPlanoDeAulaId(planoMarco.getId());
		materialRepository.deleteByPlanoDeAulaId(planoMarco.getId());
		entityManager.flush();

		assertThat(atividadeRepository.countByPlanoDeAulaId(planoMarco.getId())).isZero();
		assertThat(materialRepository.countByPlanoDeAulaId(planoMarco.getId())).isZero();
	}

	@Test
	void deveConsultarLogDeAuditoria() {
		LogAuditoria logDoPlano = DadosTeste.log(entityManager, professor,
				"CRIAR", "PlanoDeAula", planoMarco.getId());
		LogAuditoria logDaAtividade = DadosTeste.log(entityManager, professor,
				"EDITAR", "Atividade", UUID.randomUUID());
		LogAuditoria logDeOutroProfessor = DadosTeste.log(entityManager, outroProfessor,
				"CRIAR", "PlanoDeAula", planoDeOutroProfessor.getId());
		entityManager.flush();

		assertThat(logRepository.findByUsuarioIdOrderByCriadoEmDesc(professor.getId()))
				.containsExactlyInAnyOrder(logDoPlano, logDaAtividade);
		assertThat(logRepository.findByEntidadeAndEntidadeIdOrderByCriadoEmDesc(
				"PlanoDeAula", planoMarco.getId()))
				.containsExactly(logDoPlano);
		assertThat(logRepository.findByCriadoEmBetweenOrderByCriadoEmDesc(
				Instant.now().minusSeconds(3600), Instant.now().plusSeconds(3600)))
				.contains(logDoPlano, logDaAtividade, logDeOutroProfessor);
	}

	@Test
	void devePaginarComFiltroDeJoin() {
		Page<PlanoDeAula> pagina = planoRepository.findAll(
				PlanoDeAulaSpecifications.doUsuario(professor.getId())
						.and(PlanoDeAulaSpecifications.daEscola(escolaUm.getId())),
				PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "dataExecucao")));

		assertThat(pagina.getTotalElements()).isEqualTo(2);
		assertThat(pagina.getTotalPages()).isEqualTo(2);
		assertThat(pagina.getContent()).containsExactly(planoAbril);
	}

	@Test
	void deveCombinarTurmaEEscola() {
		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daTurma(turmaUm.getId()))
				.and(PlanoDeAulaSpecifications.daEscola(escolaUm.getId()))))
				.containsExactly(planoMarco);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.daTurma(turmaUm.getId()))
				.and(PlanoDeAulaSpecifications.daEscola(escolaDois.getId()))))
				.isEmpty();
	}

	@Test
	void deveIncluirBordasNoFiltroDeData() {
		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(
						LocalDate.of(2026, 3, 10), LocalDate.of(2026, 5, 5)))))
				.containsExactlyInAnyOrder(planoMarco, planoAbril, planoMaio);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comDataExecucaoEntre(
						LocalDate.of(2026, 3, 11), LocalDate.of(2026, 4, 19)))))
				.isEmpty();
	}

	@Test
	void deveIsolarPorDonoComFiltrosDeEscolaEStatus() {
		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(outroProfessor.getId())
				.and(PlanoDeAulaSpecifications.daEscola(escolaUm.getId()))))
				.containsExactly(planoDeOutroProfessor);

		assertThat(planos(PlanoDeAulaSpecifications.doUsuario(outroProfessor.getId())
				.and(PlanoDeAulaSpecifications.comStatus(StatusPlanoDeAula.ARQUIVADO))))
				.isEmpty();
	}

	@Test
	void deveUsarFindOneCountEExistsComSpecification() {
		Specification<PlanoDeAula> concluidos = PlanoDeAulaSpecifications.doUsuario(professor.getId())
				.and(PlanoDeAulaSpecifications.comStatus(StatusPlanoDeAula.CONCLUIDO));

		assertThat(planoRepository.findOne(concluidos)).contains(planoAbril);
		assertThat(planoRepository.count(concluidos)).isEqualTo(1);
		assertThat(planoRepository.exists(concluidos)).isTrue();
		assertThat(planoRepository.exists(PlanoDeAulaSpecifications.doUsuario(outroProfessor.getId())
				.and(PlanoDeAulaSpecifications.comStatus(StatusPlanoDeAula.CONCLUIDO))))
				.isFalse();
	}

	@Test
	void deveOrdenarComFindAllESort() {
		assertThat(planoRepository.findAll(
				PlanoDeAulaSpecifications.doUsuario(professor.getId()),
				Sort.by(Sort.Direction.ASC, "dataExecucao")))
				.containsExactly(planoMarco, planoAbril, planoMaio);
	}

	@Test
	void deveComporComAllOf() {
		Specification<PlanoDeAula> spec = Specification.allOf(
				PlanoDeAulaSpecifications.doUsuario(professor.getId()),
				PlanoDeAulaSpecifications.daEscola(escolaUm.getId()),
				PlanoDeAulaSpecifications.comStatus(StatusPlanoDeAula.RASCUNHO));

		assertThat(planos(spec)).containsExactly(planoMarco);
	}

	@Test
	void deveExigirUsuarioNoFiltroDeDono() {
		assertThatThrownBy(() -> PlanoDeAulaSpecifications.doUsuario(null))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("usuarioId");
	}

	@Test
	void deveCarregarObjetosEHabilidadesDoPlano() {
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "Anos Iniciais", "Objeto do plano");
		Habilidade habilidade = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "EF01CO99", "Anos Iniciais");
		planoMarco.getObjetosConhecimento().add(objeto);
		planoMarco.getHabilidades().add(habilidade);
		entityManager.flush();
		entityManager.clear();

		PlanoDeAula recarregado = planoRepository.findById(planoMarco.getId()).orElseThrow();

		assertThat(recarregado.getObjetosConhecimento()).containsExactly(objeto);
		assertThat(recarregado.getHabilidades()).containsExactly(habilidade);
	}

	private java.util.List<PlanoDeAula> planos(Specification<PlanoDeAula> spec) {
		return planoRepository.findAll(spec);
	}

}
