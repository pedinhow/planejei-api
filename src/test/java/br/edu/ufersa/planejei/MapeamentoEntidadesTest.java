package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.escola.entity.Escola;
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
 * Valida o mapeamento objeto-relacional da Etapa 3.1.
 *
 * <p>Como o Hibernate está em {@code ddl-auto: validate}, o simples fato de o
 * contexto subir já prova que entidades e tabelas coincidem. Os testes abaixo
 * vão além: persistem os objetos para exercitar UUID, timestamps e chaves
 * estrangeiras.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MapeamentoEntidadesTest {

	@Autowired
	private EntityManager entityManager;

	@Test
	void devePersistirEscolaTurmaEBimestre() {
		Usuario usuario = new Usuario();
		usuario.setNome("Professor de Teste");
		usuario.setEmail("mapeamento@planejei.local");
		usuario.setSenhaHash("hash-de-teste");
		entityManager.persist(usuario);

		Escola escola = new Escola();
		escola.setUsuario(usuario);
		escola.setNome("Escola Municipal de Teste");
		entityManager.persist(escola);

		Turma turma = new Turma();
		turma.setNome("A");
		turma.setAnoSerie("1º ano");
		turma.setEscola(escola);
		entityManager.persist(turma);

		Bimestre bimestre = new Bimestre();
		bimestre.setNome("1º bimestre");
		bimestre.setDataInicio(LocalDate.of(2026, 2, 1));
		bimestre.setDataFim(LocalDate.of(2026, 4, 30));
		bimestre.setUsuario(usuario);
		entityManager.persist(bimestre);

		entityManager.flush();

		assertThat(usuario.getId()).isNotNull();
		assertThat(usuario.getCriadoEm()).isNotNull();
		assertThat(usuario.getAtualizadoEm()).isNotNull();
		assertThat(escola.getId()).isNotNull();
		assertThat(escola.getUsuario().getId()).isEqualTo(usuario.getId());
		assertThat(turma.getId()).isNotNull();
		assertThat(bimestre.getId()).isNotNull();
		assertThat(bimestre.isArquivado()).isFalse();
	}

	@Test
	void deveTerDisciplinaPortuguesSemeada() {
		Long total = entityManager.createQuery(
						"select count(d) from Disciplina d where d.nome = :nome", Long.class)
				.setParameter("nome", "Português")
				.getSingleResult();

		assertThat(total).isEqualTo(1L);
	}

}
