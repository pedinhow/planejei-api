package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida o mapeamento das entidades da BNCC (Etapa 3.2).
 *
 * <p>O teste cobre os dois agrupadores: campo/prática (Português) e eixo
 * (Computação), além da relação N:N entre habilidade e objeto.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MapeamentoBnccTest {

	@Autowired
	private EntityManager entityManager;

	@Test
	void devePersistirObjetosEHabilidadesDosDoisTipos() {
		Disciplina portugues = entityManager.createQuery(
						"select d from Disciplina d where d.nome = :nome", Disciplina.class)
				.setParameter("nome", "Português")
				.getSingleResult();

		ObjetoConhecimento objetoPortugues = new ObjetoConhecimento();
		objetoPortugues.setTipo(TipoObjetoConhecimento.DISCIPLINA);
		objetoPortugues.setEtapa("Ensino Fundamental – Anos Iniciais");
		objetoPortugues.setCampoAtuacao("Campo da vida cotidiana");
		objetoPortugues.setPraticaLinguagem("Leitura/escuta");
		objetoPortugues.setNome("Reconstrução das condições de produção e recepção de textos");
		objetoPortugues.setDisciplina(portugues);
		entityManager.persist(objetoPortugues);

		ObjetoConhecimento objetoComputacao = new ObjetoConhecimento();
		objetoComputacao.setTipo(TipoObjetoConhecimento.COMPUTACAO);
		objetoComputacao.setEtapa("Educação Infantil");
		objetoComputacao.setEixo("Pensamento Computacional");
		objetoComputacao.setNome("Noções de algoritmo");
		objetoComputacao.setDescricao("Sequências de passos para resolver problemas.");
		entityManager.persist(objetoComputacao);

		Habilidade habilidadePortugues = new Habilidade();
		habilidadePortugues.setTipo(TipoObjetoConhecimento.DISCIPLINA);
		habilidadePortugues.setCodigo("TST15LP01");
		habilidadePortugues.setDescricao("Identificar a função social de textos.");
		habilidadePortugues.setEtapa("Ensino Fundamental – Anos Iniciais");
		habilidadePortugues.getObjetos().add(objetoPortugues);
		entityManager.persist(habilidadePortugues);

		Habilidade habilidadeComputacao = new Habilidade();
		habilidadeComputacao.setTipo(TipoObjetoConhecimento.COMPUTACAO);
		habilidadeComputacao.setCodigo("TST03CO01");
		habilidadeComputacao.setDescricao("Reconhecer dispositivos computacionais do cotidiano.");
		habilidadeComputacao.setEixo("Pensamento Computacional");
		habilidadeComputacao.setEtapa("Educação Infantil");
		habilidadeComputacao.getObjetos().add(objetoComputacao);
		entityManager.persist(habilidadeComputacao);

		entityManager.flush();
		entityManager.clear();

		Habilidade recarregada = entityManager.createQuery(
						"select h from Habilidade h join fetch h.objetos where h.codigo = :codigo", Habilidade.class)
				.setParameter("codigo", "TST15LP01")
				.getSingleResult();

		assertThat(recarregada.getId()).isNotNull();
		assertThat(recarregada.getObjetos()).hasSize(1);
		assertThat(recarregada.getObjetos().iterator().next().getNome())
				.isEqualTo("Reconstrução das condições de produção e recepção de textos");
		assertThat(objetoComputacao.getDisciplina()).isNull();
	}

}
