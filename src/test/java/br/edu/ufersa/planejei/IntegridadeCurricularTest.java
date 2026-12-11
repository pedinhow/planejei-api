package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.suporte.DadosTeste;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integridade curricular introduzida na V19: etapa e ano da turma são
 * comparados com habilidades e objetos, e Computação permanece transversal
 * no que diz respeito à disciplina.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class IntegridadeCurricularTest {

	private static final LocalDate DATA = LocalDate.of(2026, 3, 10);

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private BimestreService bimestreService;

	@Autowired
	private TurmaService turmaService;

	@Autowired
	private PlanoDeAulaService planoDeAulaService;

	private Usuario professor;
	private Escola escola;
	private Disciplina portugues;
	private Turma turma;

	@BeforeEach
	void setUp() {
		professor = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Professor", "ic-" + UUID.randomUUID() + "@planejei.local", "hash", null));
		escola = DadosTeste.escola(entityManager, professor);
		portugues = DadosTeste.portugues(entityManager);
		turma = turma("Ensino Fundamental", 5);
		bimestreService.criar(new DadosBimestreCommand(
				"1º bimestre", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30)),
				professor.getId());
	}

	@Test
	void aceitaHabilidadeDaMesmaEtapaEAno() {
		Habilidade habilidade = habilidade(TipoObjetoConhecimento.DISCIPLINA,
				"Ensino Fundamental", 5, 5, portugues);

		PlanoDeAula plano = criar(comando(turma, Set.of(), Set.of(habilidade.getId())));

		assertThat(plano.getHabilidades()).extracting(Habilidade::getId)
				.containsExactly(habilidade.getId());
	}

	@Test
	void rejeitaHabilidadeDeAnoIncompativel() {
		Habilidade habilidade = habilidade(TipoObjetoConhecimento.DISCIPLINA,
				"Ensino Fundamental", 9, 9, portugues);

		assertThatThrownBy(() -> criar(comando(turma, Set.of(), Set.of(habilidade.getId()))))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("ano incompatível");
	}

	@Test
	void rejeitaHabilidadeDeEtapaIncompativel() {
		Habilidade habilidade = habilidade(TipoObjetoConhecimento.COMPUTACAO,
				"Educação Infantil", null, null, null);

		assertThatThrownBy(() -> criar(comando(turma, Set.of(), Set.of(habilidade.getId()))))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("etapa incompatível");
	}

	@Test
	void rejeitaObjetoDeEtapaIncompativel() {
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager, portugues,
				TipoObjetoConhecimento.DISCIPLINA, "Educação Infantil",
				"Objeto de EI " + UUID.randomUUID());

		assertThatThrownBy(() -> criar(comando(turma, Set.of(objeto.getId()), Set.of())))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Objeto de conhecimento de etapa incompatível");
	}

	@Test
	void aceitaComputacaoTransversalDaMesmaEtapa() {
		Habilidade habilidade = habilidade(TipoObjetoConhecimento.COMPUTACAO,
				"Ensino Fundamental", 1, 9, null);
		ObjetoConhecimento objeto = DadosTeste.objeto(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "Ensino Fundamental",
				"Noções de algoritmo " + UUID.randomUUID());

		PlanoDeAula plano = criar(comando(turma, Set.of(objeto.getId()),
				Set.of(habilidade.getId())));

		assertThat(plano.getHabilidades()).extracting(Habilidade::getId)
				.containsExactly(habilidade.getId());
		assertThat(plano.getObjetosConhecimento()).extracting(ObjetoConhecimento::getId)
				.containsExactly(objeto.getId());
	}

	@Test
	void turmaSemEtapaReconhecidaMantemComportamentoAnterior() {
		Turma legada = turma(null, null);
		Habilidade habilidade = habilidade(TipoObjetoConhecimento.COMPUTACAO,
				"Educação Infantil", null, null, null);

		PlanoDeAula plano = criar(comando(legada, Set.of(), Set.of(habilidade.getId())));

		assertThat(plano.getTurma().getId()).isEqualTo(legada.getId());
	}

	@Test
	void atualizacaoValidaEtapaEAnoDaNovaTurma() {
		Habilidade habilidade = habilidade(TipoObjetoConhecimento.DISCIPLINA,
				"Ensino Fundamental", 5, 5, portugues);
		PlanoDeAula plano = criar(comando(turma, Set.of(), Set.of(habilidade.getId())));
		Turma outraTurma = turma("Ensino Fundamental", 9);

		assertThatThrownBy(() -> planoDeAulaService.atualizar(plano.getId(),
				comando(outraTurma, Set.of(), Set.of(habilidade.getId())), professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("ano incompatível");
	}

	@Test
	void derivaEtapaEAnoDeAnoSerieReconhecido() {
		Turma criada = turmaService.criar(
				new DadosTurmaCommand("5º B", "5º ano", escola.getId()), professor.getId());

		assertThat(criada.getEtapa()).isEqualTo("Ensino Fundamental");
		assertThat(criada.getAno()).isEqualTo(5);
		assertThat(turmaService.buscarResposta(criada.getId(), professor.getId()).etapa())
				.isEqualTo("Ensino Fundamental");
		assertThat(turmaService.buscarResposta(criada.getId(), professor.getId()).ano())
				.isEqualTo(5);
	}

	@Test
	void derivaEtapaDaEducacaoInfantilSemAno() {
		Turma criada = turmaService.criar(
				new DadosTurmaCommand("Berçário", "Educação Infantil", escola.getId()),
				professor.getId());

		assertThat(criada.getEtapa()).isEqualTo("Educação Infantil");
		assertThat(criada.getAno()).isNull();
	}

	@Test
	void naoDerivaEtapaDeAnoSerieNaoReconhecido() {
		Turma criada = turmaService.criar(
				new DadosTurmaCommand("EJA", "EJA", escola.getId()), professor.getId());

		assertThat(criada.getEtapa()).isNull();
		assertThat(criada.getAno()).isNull();
	}

	@Test
	void etapaExplicitaPrevaleceSobreAnoSerie() {
		Turma criada = turmaService.criar(new DadosTurmaCommand(
				"Infantil A", "5º ano", "Educação Infantil", null, escola.getId()),
				professor.getId());

		assertThat(criada.getEtapa()).isEqualTo("Educação Infantil");
		assertThat(criada.getAno()).isNull();
	}

	@Test
	void rejeitaAnoEmTurmaDaEducacaoInfantil() {
		assertThatThrownBy(() -> turmaService.criar(new DadosTurmaCommand(
				"Infantil B", "Educação Infantil", "Educação Infantil", 5, escola.getId()),
				professor.getId()))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Educação Infantil não possui ano");
	}

	private Turma turma(String etapa, Integer ano) {
		Turma criada = DadosTeste.turma(entityManager, escola);
		criada.setEtapa(etapa);
		criada.setAno(ano);
		return criada;
	}

	private Habilidade habilidade(TipoObjetoConhecimento tipo, String etapa,
			Integer anoInicial, Integer anoFinal, Disciplina disciplina) {
		Habilidade criada = DadosTeste.habilidade(entityManager, tipo,
				"IC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), etapa);
		criada.setAnoInicial(anoInicial);
		criada.setAnoFinal(anoFinal);
		if (disciplina != null) {
			criada.getObjetos().add(DadosTeste.objeto(entityManager, disciplina,
					TipoObjetoConhecimento.DISCIPLINA, etapa,
					"Objeto " + UUID.randomUUID()));
		}
		return criada;
	}

	private DadosPlanoCommand comando(Turma destino, Set<UUID> objetos, Set<UUID> habilidades) {
		return new DadosPlanoCommand("Aula", "Objetivo", "Metodologia", null, null, null,
				DATA, 2, null, destino.getId(), portugues.getId(), null, objetos, habilidades);
	}

	private PlanoDeAula criar(DadosPlanoCommand comando) {
		return planoDeAulaService.criar(comando, professor.getId());
	}

}
