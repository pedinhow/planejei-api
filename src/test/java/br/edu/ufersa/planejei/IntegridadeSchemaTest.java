package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testa as constraints e cascatas que o modelo depende.
 *
 * <p>São testes de integração com o PostgreSQL: cada método roda em uma
 * transação e sofre rollback no final, então não deixam dados no banco.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class IntegridadeSchemaTest {

	@Autowired
	private EntityManager entityManager;

	@Test
	void deveRejeitarEmailDuplicado() {
		entityManager.persist(usuario("duplicado@planejei.local"));
		entityManager.persist(usuario("duplicado@planejei.local"));

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarCodigoDeHabilidadeDuplicado() {
		entityManager.persist(habilidade("EF99LP99"));
		entityManager.persist(habilidade("EF99LP99"));

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarStatusInvalidoNoPlano() {
		PlanoDeAula plano = planoValido();
		entityManager.persist(plano);
		entityManager.flush();

		assertThatThrownBy(() -> entityManager.createNativeQuery(
						"UPDATE plano_de_aula SET status = 'INVALIDO' WHERE id = :id")
				.setParameter("id", plano.getId())
				.executeUpdate())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarDuracaoNaoPositiva() {
		PlanoDeAula plano = planoValido();
		plano.setDuracaoHorasAula(0);
		entityManager.persist(plano);

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarTamanhoNegativoDeMaterial() {
		PlanoDeAula plano = planoValido();
		entityManager.persist(plano);
		entityManager.flush();

		MaterialApoio material = new MaterialApoio();
		material.setNomeOriginal("arquivo.pdf");
		material.setContentType("application/pdf");
		material.setTamanho(-1);
		material.setCaminho("/arquivos/arquivo.pdf");
		material.setPlanoDeAula(plano);
		entityManager.persist(material);

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarVinculoDuplicadoDeObjeto() {
		PlanoDeAula plano = planoValido();
		entityManager.persist(plano);

		ObjetoConhecimento objeto = objeto(null, TipoObjetoConhecimento.COMPUTACAO, "Objeto único");
		entityManager.persist(objeto);

		plano.getObjetosConhecimento().add(objeto);
		entityManager.flush();

		assertThatThrownBy(() -> entityManager.createNativeQuery(
						"INSERT INTO plano_de_aula_objeto_conhecimento "
								+ "(plano_de_aula_id, objeto_conhecimento_id) VALUES (:plano, :objeto)")
				.setParameter("plano", plano.getId())
				.setParameter("objeto", objeto.getId())
				.executeUpdate())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveAceitarComputacaoSemDisciplina() {
		ObjetoConhecimento objeto = objeto(null, TipoObjetoConhecimento.COMPUTACAO, "Noções de algoritmo");
		entityManager.persist(objeto);
		entityManager.flush();

		assertThat(objeto.getId()).isNotNull();
		assertThat(objeto.getDisciplina()).isNull();
	}

	@Test
	void deveRejeitarObjetoDeDisciplinaSemDisciplina() {
		ObjetoConhecimento objeto = objeto(null, TipoObjetoConhecimento.DISCIPLINA, "Objeto sem disciplina");
		entityManager.persist(objeto);

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarObjetoDeDisciplinaDuplicado() {
		Disciplina portugues = portugues();
		entityManager.persist(objeto(portugues, TipoObjetoConhecimento.DISCIPLINA, "Objeto repetido"));
		entityManager.persist(objeto(portugues, TipoObjetoConhecimento.DISCIPLINA, "Objeto repetido"));

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRejeitarObjetoDeComputacaoDuplicado() {
		entityManager.persist(objeto(null, TipoObjetoConhecimento.COMPUTACAO, "Objeto repetido"));
		entityManager.persist(objeto(null, TipoObjetoConhecimento.COMPUTACAO, "Objeto repetido"));

		assertThatThrownBy(() -> entityManager.flush())
				.isInstanceOf(PersistenceException.class);
	}

	@Test
	void deveRemoverDependentesAoApagarPlano() {
		PlanoDeAula plano = planoValido();
		ObjetoConhecimento objeto = objeto(null, TipoObjetoConhecimento.COMPUTACAO, "Objeto do plano");
		Habilidade habilidade = habilidade("EF99CO99");

		entityManager.persist(objeto);
		entityManager.persist(habilidade);
		plano.getObjetosConhecimento().add(objeto);
		plano.getHabilidades().add(habilidade);
		entityManager.persist(plano);

		Atividade atividade = new Atividade();
		atividade.setDescricao("Atividade do plano");
		atividade.setPlanoDeAula(plano);
		entityManager.persist(atividade);

		MaterialApoio material = new MaterialApoio();
		material.setNomeOriginal("material.pdf");
		material.setContentType("application/pdf");
		material.setTamanho(100);
		material.setCaminho("/materiais/material.pdf");
		material.setPlanoDeAula(plano);
		entityManager.persist(material);

		entityManager.flush();
		UUID planoId = plano.getId();

		entityManager.createNativeQuery("DELETE FROM plano_de_aula WHERE id = :id")
				.setParameter("id", planoId)
				.executeUpdate();
		entityManager.clear();

		assertThat(contar("select count(a) from Atividade a where a.planoDeAula.id = :id", planoId))
				.isZero();
		assertThat(contar("select count(m) from MaterialApoio m where m.planoDeAula.id = :id", planoId))
				.isZero();
		assertThat(contarNativo(
				"select count(*) from plano_de_aula_objeto_conhecimento where plano_de_aula_id = :id", planoId))
				.isZero();
		assertThat(contarNativo(
				"select count(*) from plano_de_aula_habilidade where plano_de_aula_id = :id", planoId))
				.isZero();
	}

	@Test
	void deveAnularBimestreAoApagarBimestre() {
		Usuario usuario = usuario("bimestre@planejei.local");
		entityManager.persist(usuario);

		Bimestre bimestre = new Bimestre();
		bimestre.setNome("1º bimestre");
		bimestre.setDataInicio(LocalDate.of(2026, 2, 1));
		bimestre.setDataFim(LocalDate.of(2026, 4, 30));
		bimestre.setUsuario(usuario);
		entityManager.persist(bimestre);

		PlanoDeAula plano = planoValido(usuario);
		plano.setBimestre(bimestre);
		entityManager.persist(plano);
		entityManager.flush();

		UUID planoId = plano.getId();
		entityManager.createNativeQuery("DELETE FROM bimestre WHERE id = :id")
				.setParameter("id", bimestre.getId())
				.executeUpdate();
		entityManager.clear();

		PlanoDeAula recarregado = entityManager.find(PlanoDeAula.class, planoId);
		assertThat(recarregado.getBimestre()).isNull();
	}

	private Usuario usuario(String email) {
		Usuario usuario = new Usuario();
		usuario.setNome("Professor de Teste");
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-de-teste");
		return usuario;
	}

	private Escola escola(Usuario usuario) {
		Escola escola = new Escola();
		escola.setUsuario(usuario);
		escola.setNome("Escola de Teste");
		return escola;
	}

	private Turma turma(Escola escola) {
		Turma turma = new Turma();
		turma.setNome("A");
		turma.setAnoSerie("5º ano");
		turma.setEscola(escola);
		return turma;
	}

	private Disciplina portugues() {
		return entityManager.createQuery(
						"select d from Disciplina d where d.nome = :nome", Disciplina.class)
				.setParameter("nome", "Português")
				.getSingleResult();
	}

	private PlanoDeAula planoValido() {
		Usuario usuario = usuario("plano-" + UUID.randomUUID() + "@planejei.local");
		entityManager.persist(usuario);
		return planoValido(usuario);
	}

	private PlanoDeAula planoValido(Usuario usuario) {
		Escola escola = escola(usuario);
		entityManager.persist(escola);

		Turma turma = turma(escola);
		entityManager.persist(turma);

		PlanoDeAula plano = new PlanoDeAula();
		plano.setTitulo("Plano de teste");
		plano.setDataExecucao(LocalDate.of(2026, 5, 12));
		plano.setUsuario(usuario);
		plano.setTurma(turma);
		plano.setDisciplina(portugues());
		return plano;
	}

	private ObjetoConhecimento objeto(Disciplina disciplina, TipoObjetoConhecimento tipo, String nome) {
		ObjetoConhecimento objeto = new ObjetoConhecimento();
		objeto.setTipo(tipo);
		objeto.setEtapa("Ensino Fundamental – Anos Iniciais");
		objeto.setNome(nome);
		objeto.setDisciplina(disciplina);
		return objeto;
	}

	private Habilidade habilidade(String codigo) {
		Habilidade habilidade = new Habilidade();
		habilidade.setTipo(TipoObjetoConhecimento.COMPUTACAO);
		habilidade.setCodigo(codigo);
		habilidade.setDescricao("Habilidade de teste");
		habilidade.setEtapa("Ensino Fundamental – Anos Iniciais");
		return habilidade;
	}

	private long contar(String jpql, UUID id) {
		return entityManager.createQuery(jpql, Long.class)
				.setParameter("id", id)
				.getSingleResult();
	}

	private long contarNativo(String sql, UUID id) {
		Number total = (Number) entityManager.createNativeQuery(sql)
				.setParameter("id", id)
				.getSingleResult();
		return total.longValue();
	}

}
