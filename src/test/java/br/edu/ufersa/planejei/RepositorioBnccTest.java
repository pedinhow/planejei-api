package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.repository.HabilidadeRepository;
import br.edu.ufersa.planejei.bncc.repository.ObjetoConhecimentoRepository;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testa os filtros de objetos de conhecimento e habilidades, incluindo o
 * caso de Computação sem disciplina.
 *
 * <p>A carga oficial da BNCC (V10) está presente no banco de teste. Por isso
 * as consultas filtram a etapa própria deste teste; sem isso, as asserções de
 * contagem veriam também os 495 registros oficiais.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositorioBnccTest {

	private static final String ETAPA = "Etapa de Teste BNCC";

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private ObjetoConhecimentoRepository objetoRepository;

	@Autowired
	private HabilidadeRepository habilidadeRepository;

	private Disciplina portugues;
	private ObjetoConhecimento objetoA;
	private ObjetoConhecimento objetoB;
	private ObjetoConhecimento objetoComputacao;
	private Habilidade habilidadeA;
	private Habilidade habilidadeB;
	private Habilidade habilidadeComputacao;

	@BeforeEach
	void setUp() {
		portugues = DadosTeste.portugues(entityManager);

		objetoA = DadosTeste.objeto(entityManager, portugues,
				TipoObjetoConhecimento.DISCIPLINA, ETAPA, "Objeto A");
		objetoB = DadosTeste.objeto(entityManager, portugues,
				TipoObjetoConhecimento.DISCIPLINA, ETAPA, "Objeto B");
		objetoComputacao = DadosTeste.objeto(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, ETAPA, "Objeto C");

		habilidadeA = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.DISCIPLINA, "TST01LP01", ETAPA);
		habilidadeA.setAnoInicial(1);
		habilidadeA.setAnoFinal(5);
		habilidadeA.getObjetos().add(objetoA);

		habilidadeB = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.DISCIPLINA, "TST01LP02", ETAPA);
		habilidadeB.setAnoInicial(6);
		habilidadeB.setAnoFinal(9);
		habilidadeB.getObjetos().add(objetoA);
		habilidadeB.getObjetos().add(objetoB);

		habilidadeComputacao = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, "TST01CO01", ETAPA);
		habilidadeComputacao.setAnoInicial(1);
		habilidadeComputacao.setAnoFinal(9);
		habilidadeComputacao.getObjetos().add(objetoComputacao);

		entityManager.flush();
	}

	@Test
	void deveFiltrarObjetosPorTipoDisciplinaEEtapa() {
		assertThat(objetoRepository.buscar(null, null, ETAPA, null)).hasSize(3);
		assertThat(objetoRepository.buscar(TipoObjetoConhecimento.DISCIPLINA, null, ETAPA, null))
				.hasSize(2);
		assertThat(objetoRepository.buscar(TipoObjetoConhecimento.COMPUTACAO, null, ETAPA, null))
				.containsExactly(objetoComputacao);
		assertThat(objetoRepository.buscar(null, portugues.getId(), ETAPA, null)).hasSize(2);
		assertThat(objetoRepository.buscar(
				TipoObjetoConhecimento.DISCIPLINA, portugues.getId(), ETAPA, null))
				.containsExactlyInAnyOrder(objetoA, objetoB);
		assertThat(objetoRepository.buscar(
				TipoObjetoConhecimento.COMPUTACAO, portugues.getId(), ETAPA, null))
				.isEmpty();
	}

	@Test
	void deveFiltrarHabilidadesPorTipoEObjeto() {
		assertThat(habilidadeRepository.findByCodigo("TST01LP01")).contains(habilidadeA);
		assertThat(habilidadeRepository.existsByCodigo("TST01LP01")).isTrue();
		assertThat(habilidadeRepository.buscar(null, null, ETAPA, null)).hasSize(3);
		assertThat(habilidadeRepository.buscar(TipoObjetoConhecimento.DISCIPLINA, null, ETAPA, null))
				.hasSize(2);
		assertThat(habilidadeRepository.buscar(null, objetoA.getId(), ETAPA, null))
				.containsExactlyInAnyOrder(habilidadeA, habilidadeB);
		assertThat(habilidadeRepository.buscar(
				TipoObjetoConhecimento.DISCIPLINA, objetoA.getId(), ETAPA, null))
				.containsExactlyInAnyOrder(habilidadeA, habilidadeB);
		assertThat(habilidadeRepository.buscar(
				TipoObjetoConhecimento.COMPUTACAO, objetoA.getId(), ETAPA, null))
				.isEmpty();
		assertThat(habilidadeRepository.buscar(null, objetoComputacao.getId(), ETAPA, null))
				.containsExactly(habilidadeComputacao);
	}

	@Test
	void deveRetornarTodosOsObjetosDeDisciplinaSemFiltroDeDisciplina() {
		assertThat(objetoRepository.buscar(TipoObjetoConhecimento.DISCIPLINA, null, ETAPA, null))
				.containsExactlyInAnyOrder(objetoA, objetoB);
	}

	@Test
	void deveFiltrarComputacaoPorEtapa() {
		assertThat(objetoRepository.buscar(null, null, ETAPA, null))
				.contains(objetoComputacao);
		assertThat(objetoRepository.buscar(
				TipoObjetoConhecimento.COMPUTACAO, null, "Etapa inexistente", null))
				.isEmpty();
		assertThat(objetoRepository.buscar(null, null, "Etapa inexistente", null)).isEmpty();
	}

	@Test
	void deveFiltrarObjetosPorAno() {
		assertThat(objetoRepository.buscar(null, null, ETAPA, 1))
				.containsExactlyInAnyOrder(objetoA, objetoComputacao);
		assertThat(objetoRepository.buscar(null, null, ETAPA, 7))
				.containsExactlyInAnyOrder(objetoA, objetoB, objetoComputacao);
		assertThat(objetoRepository.buscar(TipoObjetoConhecimento.DISCIPLINA, null, ETAPA, 9))
				.containsExactlyInAnyOrder(objetoA, objetoB);
	}

	@Test
	void deveFiltrarHabilidadesPorAno() {
		assertThat(habilidadeRepository.buscar(null, null, ETAPA, 1))
				.containsExactlyInAnyOrder(habilidadeA, habilidadeComputacao);
		assertThat(habilidadeRepository.buscar(null, null, ETAPA, 7))
				.containsExactlyInAnyOrder(habilidadeB, habilidadeComputacao);
		assertThat(habilidadeRepository.buscar(
				TipoObjetoConhecimento.COMPUTACAO, null, ETAPA, 9))
				.containsExactly(habilidadeComputacao);
	}

	@Test
	void deveOrdenarObjetosPorEtapaENome() {
		ObjetoConhecimento objetoOutraEtapa = DadosTeste.objeto(entityManager, portugues,
				TipoObjetoConhecimento.DISCIPLINA, ETAPA + " B", "Objeto A");
		entityManager.flush();

		List<ObjetoConhecimento> resultado = objetoRepository.buscar(null, null, null, null)
				.stream()
				.filter(objeto -> objeto.getEtapa().startsWith(ETAPA))
				.toList();

		assertThat(resultado)
				.containsExactly(objetoA, objetoB, objetoComputacao, objetoOutraEtapa);
	}

	@Test
	void deveManterHabilidadeSemObjetoNaBusca() {
		Habilidade semObjeto = DadosTeste.habilidade(entityManager,
				TipoObjetoConhecimento.DISCIPLINA, "TST01LP99", ETAPA);
		entityManager.flush();

		assertThat(habilidadeRepository.buscar(null, null, ETAPA, null)).contains(semObjeto);
		assertThat(habilidadeRepository.buscar(TipoObjetoConhecimento.DISCIPLINA, null, ETAPA, null))
				.contains(semObjeto);
		assertThat(habilidadeRepository.buscar(null, objetoA.getId(), ETAPA, null))
				.doesNotContain(semObjeto);
	}

	@Test
	void deveRetornarVazioParaCodigoInexistente() {
		assertThat(habilidadeRepository.findByCodigo("XX00XX00")).isEmpty();
		assertThat(habilidadeRepository.existsByCodigo("XX00XX00")).isFalse();
	}

	@Test
	void deveCalcularFaixaDeAnosDeUmUnicoObjeto() {
		List<Object[]> faixas = objetoRepository.buscarFaixaAnosPorId(objetoA.getId());

		assertThat(faixas).hasSize(1);
		assertThat(((Number) faixas.get(0)[0]).intValue()).isEqualTo(1);
		assertThat(((Number) faixas.get(0)[1]).intValue()).isEqualTo(9);
	}

	@Test
	void deveRetornarAnosNulosParaObjetoSemHabilidade() {
		ObjetoConhecimento isolado = DadosTeste.objeto(entityManager,
				TipoObjetoConhecimento.COMPUTACAO, ETAPA, "Objeto isolado");
		entityManager.flush();

		List<Object[]> faixas = objetoRepository.buscarFaixaAnosPorId(isolado.getId());

		assertThat(faixas).hasSize(1);
		assertThat(faixas.get(0)[0]).isNull();
		assertThat(faixas.get(0)[1]).isNull();
	}

}
