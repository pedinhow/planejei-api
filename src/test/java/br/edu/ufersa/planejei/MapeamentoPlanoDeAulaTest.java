package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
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
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida o mapeamento da Etapa 3.3: plano de aula com várias habilidades e
 * objetos por área, atividades, material de apoio e log de auditoria.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MapeamentoPlanoDeAulaTest {

	@Autowired
	private EntityManager entityManager;

	@Test
	void devePersistirPlanoComLigacoesAtividadesMaterialEAuditoria() {
		Disciplina portugues = entityManager.createQuery(
						"select d from Disciplina d where d.nome = :nome", Disciplina.class)
				.setParameter("nome", "Português")
				.getSingleResult();

		Usuario usuario = new Usuario();
		usuario.setNome("Professor do Plano");
		usuario.setEmail("plano@planejei.local");
		usuario.setSenhaHash("hash-de-teste");
		entityManager.persist(usuario);

		Escola escola = new Escola();
		escola.setUsuario(usuario);
		escola.setNome("Escola do Plano");
		entityManager.persist(escola);

		Turma turma = new Turma();
		turma.setNome("A");
		turma.setAnoSerie("5º ano");
		turma.setEscola(escola);
		entityManager.persist(turma);

		Bimestre bimestre = new Bimestre();
		bimestre.setNome("2º bimestre");
		bimestre.setDataInicio(LocalDate.of(2026, 5, 1));
		bimestre.setDataFim(LocalDate.of(2026, 8, 31));
		bimestre.setUsuario(usuario);
		entityManager.persist(bimestre);

		ObjetoConhecimento objetoPortugues = novoObjeto(portugues, TipoObjetoConhecimento.DISCIPLINA,
				"Leitura colaborativa");
		ObjetoConhecimento objetoComputacao = novoObjeto(null, TipoObjetoConhecimento.COMPUTACAO,
				"Decomposição de problemas");
		entityManager.persist(objetoPortugues);
		entityManager.persist(objetoComputacao);

		Habilidade habilidadePortugues = novaHabilidade(TipoObjetoConhecimento.DISCIPLINA, "TST05LP01",
				"Ler e compreender textos com autonomia.");
		Habilidade habilidadeComputacao = novaHabilidade(TipoObjetoConhecimento.COMPUTACAO, "TST05CO01",
				"Dividir um problema em partes menores.");
		entityManager.persist(habilidadePortugues);
		entityManager.persist(habilidadeComputacao);

		PlanoDeAula plano = new PlanoDeAula();
		plano.setTitulo("Leitura e decomposição de problemas");
		plano.setObjetivo("Ler um texto e identificar as partes do problema.");
		plano.setMetodologia("Leitura em duplas seguida de discussão.");
		plano.setRecursosTecnologicos("Projetor");
		plano.setMateriaisDidaticos("Texto impresso");
		plano.setReferencias("BNCC, Língua Portuguesa");
		plano.setDataExecucao(LocalDate.of(2026, 5, 12));
		plano.setDuracaoHorasAula(2);
		plano.setUsuario(usuario);
		plano.setTurma(turma);
		plano.setDisciplina(portugues);
		plano.setBimestre(bimestre);
		plano.getObjetosConhecimento().add(objetoPortugues);
		plano.getObjetosConhecimento().add(objetoComputacao);
		plano.getHabilidades().add(habilidadePortugues);
		plano.getHabilidades().add(habilidadeComputacao);
		entityManager.persist(plano);

		Atividade atividadeSugerida = novaAtividade(plano, "Caça ao problema", true, true);
		Atividade atividadePropria = novaAtividade(plano, "Produzir um resumo", false, false);
		entityManager.persist(atividadeSugerida);
		entityManager.persist(atividadePropria);

		MaterialApoio material = new MaterialApoio();
		material.setNomeOriginal("texto.pdf");
		material.setContentType("application/pdf");
		material.setTamanho(2048L);
		material.setCaminho("/materiais/texto.pdf");
		material.setPlanoDeAula(plano);
		entityManager.persist(material);

		LogAuditoria log = new LogAuditoria();
		log.setUsuario(usuario);
		log.setAcao("CRIAR");
		log.setEntidade("PlanoDeAula");
		log.setEntidadeId(plano.getId());
		log.setDetalhes("{\"titulo\":\"Leitura e decomposição de problemas\"}");
		log.setIp("127.0.0.1");
		entityManager.persist(log);

		entityManager.flush();
		entityManager.clear();

		PlanoDeAula recarregado = entityManager.find(PlanoDeAula.class, plano.getId());

		assertThat(recarregado.getStatus()).isEqualTo(StatusPlanoDeAula.RASCUNHO);
		assertThat(recarregado.getTurma().getEscola().getNome()).isEqualTo("Escola do Plano");
		assertThat(recarregado.getObjetosConhecimento()).hasSize(2);
		assertThat(recarregado.getHabilidades()).hasSize(2);
		assertThat(recarregado.getHabilidades())
				.extracting(Habilidade::getTipo)
				.containsExactlyInAnyOrder(TipoObjetoConhecimento.DISCIPLINA, TipoObjetoConhecimento.COMPUTACAO);

		assertThat(contar("select count(a) from Atividade a where a.planoDeAula.id = :id", plano.getId()))
				.isEqualTo(2L);
		assertThat(contar("select count(m) from MaterialApoio m where m.planoDeAula.id = :id", plano.getId()))
				.isEqualTo(1L);

		LogAuditoria logRecarregado = entityManager.find(LogAuditoria.class, log.getId());
		assertThat(logRecarregado.getCriadoEm()).isNotNull();
		assertThat(logRecarregado.getDetalhes()).contains("Leitura e decomposição de problemas");
	}

	private ObjetoConhecimento novoObjeto(Disciplina disciplina, TipoObjetoConhecimento tipo, String nome) {
		ObjetoConhecimento objeto = new ObjetoConhecimento();
		objeto.setTipo(tipo);
		objeto.setEtapa("Ensino Fundamental – Anos Iniciais");
		objeto.setNome(nome);
		objeto.setDisciplina(disciplina);
		return objeto;
	}

	private Habilidade novaHabilidade(TipoObjetoConhecimento tipo, String codigo, String descricao) {
		Habilidade habilidade = new Habilidade();
		habilidade.setTipo(tipo);
		habilidade.setCodigo(codigo);
		habilidade.setDescricao(descricao);
		habilidade.setEtapa("Ensino Fundamental – Anos Iniciais");
		return habilidade;
	}

	private Atividade novaAtividade(PlanoDeAula plano, String descricao, boolean avaliativa, boolean sugerida) {
		Atividade atividade = new Atividade();
		atividade.setDescricao(descricao);
		atividade.setAvaliativa(avaliativa);
		atividade.setSugerida(sugerida);
		atividade.setPlanoDeAula(plano);
		return atividade;
	}

	private long contar(String jpql, Object id) {
		return entityManager.createQuery(jpql, Long.class)
				.setParameter("id", id)
				.getSingleResult();
	}

}
