package br.edu.ufersa.planejei;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida a infraestrutura de banco: conexão, migração Flyway e tabela inicial.
 *
 * <p>Roda contra o banco {@code planejei_test}, configurado em
 * {@code application-test.yml}. O {@code @Transactional} faz cada teste ser
 * revertido ao final, evitando resíduos entre execuções.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabaseMigrationTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void deveAplicarMigracaoV1ComSucesso() {
		Integer aplicadas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM flyway_schema_history
				WHERE version = '1' AND success = true
				""", Integer.class);

		assertThat(aplicadas).isEqualTo(1);
	}

	@Test
	void deveAplicarTodasAsMigracoesSemFalha() {
		Integer aplicadas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM flyway_schema_history
				WHERE version IS NOT NULL AND success = true
				""", Integer.class);
		Integer falhas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM flyway_schema_history
				WHERE success = false
				""", Integer.class);

		// V1..V17, V19 (integridade curricular) e V20 (revogação JWT); V18 segue reservada.
		assertThat(aplicadas).isEqualTo(19);
		assertThat(falhas).isZero();
	}

	@Test
	void deveExistirTabelaUsuario() {
		Integer tabelas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM information_schema.tables
				WHERE table_schema = 'public' AND table_name = 'usuario'
				""", Integer.class);

		assertThat(tabelas).isEqualTo(1);
	}

	@Test
	void deveExistirColunaUsuarioObrigatoriaNaEscola() {
		Integer colunas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM information_schema.columns
				WHERE table_schema = 'public'
				  AND table_name = 'escola'
				  AND column_name = 'usuario_id'
				  AND is_nullable = 'NO'
				""", Integer.class);

		assertThat(colunas).isEqualTo(1);
	}

	@Test
	void deveExistirTabelaDeAssociacaoTurmaDisciplina() {
		Integer tabelas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM information_schema.tables
				WHERE table_schema = 'public' AND table_name = 'turma_disciplina'
				""", Integer.class);

		assertThat(tabelas).isEqualTo(1);
	}

	@Test
	void deveExistirColunasDeEtapaEAnoNaTurma() {
		Integer colunas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM information_schema.columns
				WHERE table_schema = 'public'
				  AND table_name = 'turma'
				  AND column_name IN ('etapa', 'ano')
				""", Integer.class);

		assertThat(colunas).isEqualTo(2);
	}

	@Test
	void deveManterTodasAsDisciplinasSelecionaveis() {
		Integer selecionaveis = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM disciplina WHERE selecionavel = true", Integer.class);
		Integer total = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM disciplina", Integer.class);

		assertThat(selecionaveis).isEqualTo(9);
		assertThat(total).isEqualTo(9);
	}

	@Test
	void backfillSqlReconheceApenasAnosInequivocos() {
		Integer ano = jdbcTemplate.queryForObject("""
				SELECT (regexp_match(lower('5º ano'), '([1-9])[^0-9]*ano'))[1]::int
				""", Integer.class);
		Object semAno = jdbcTemplate.queryForObject("""
				SELECT regexp_match(lower('EJA'), '([1-9])[^0-9]*ano')
				""", Object.class);

		assertThat(ano).isEqualTo(5);
		assertThat(semAno).isNull();
	}

	@Test
	void naoDeveExistirTabelaUsuarioEscola() {
		Integer tabelas = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM information_schema.tables
				WHERE table_schema = 'public' AND table_name = 'usuario_escola'
				""", Integer.class);

		assertThat(tabelas).isZero();
	}

	@Test
	void deveExistirForeignKeyDaEscolaComUsuarioRestrita() {
		String deleteRule = jdbcTemplate.queryForObject("""
				SELECT rc.delete_rule
				FROM information_schema.referential_constraints rc
				WHERE rc.constraint_schema = 'public'
				  AND rc.constraint_name = 'fk_escola_usuario'
				""", String.class);

		assertThat(deleteRule).isEqualTo("RESTRICT");
	}

	@Test
	void deveGerarUuidAutomaticamenteAoInserirUsuario() {
		jdbcTemplate.update("""
				INSERT INTO usuario (nome, email, senha_hash)
				VALUES (?, ?, ?)
				""", "Professor de Teste", "teste.migracao@planejei.local", "hash-de-teste");

		UUID id = jdbcTemplate.queryForObject("""
				SELECT id FROM usuario WHERE email = ?
				""", UUID.class, "teste.migracao@planejei.local");

		assertThat(id).isNotNull();
	}

}
