package br.edu.ufersa.planejei.turma.repository;

import br.edu.ufersa.planejei.turma.entity.Turma;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso às turmas.
 *
 * <p>Turma pertence à escola, e a escola pertence a um único professor. As
 * listagens ativas excluem turmas arquivadas individualmente e turmas de
 * escolas arquivadas (RF005).</p>
 */
public interface TurmaRepository extends JpaRepository<Turma, UUID> {

	@EntityGraph(attributePaths = {"escola", "disciplinas"})
	@Query("""
			select t from Turma t
			where t.escola.id = :escolaId
			  and t.arquivado = false
			  and t.escola.arquivado = false
			order by t.nome
			""")
	List<Turma> findByEscolaIdOrderByNomeAsc(@Param("escolaId") UUID escolaId);

	@EntityGraph(attributePaths = {"escola", "disciplinas"})
	Optional<Turma> findByIdAndEscolaId(UUID id, UUID escolaId);

	boolean existsByIdAndEscolaId(UUID id, UUID escolaId);

	boolean existsByEscolaId(UUID escolaId);

	long countByEscolaId(UUID escolaId);

	@Override
	@EntityGraph(attributePaths = {"escola", "disciplinas"})
	Optional<Turma> findById(UUID id);

	@EntityGraph(attributePaths = {"escola", "disciplinas"})
	@Query("""
			select t from Turma t
			where t.escola.usuario.id = :usuarioId
			  and t.arquivado = false
			  and t.escola.arquivado = false
			order by t.escola.nome, t.nome
			""")
	List<Turma> findByUsuarioId(@Param("usuarioId") UUID usuarioId);

	@EntityGraph(attributePaths = {"escola", "disciplinas"})
	@Query("""
			select t from Turma t
			where t.escola.usuario.id = :usuarioId
			  and t.arquivado = true
			  and t.escola.arquivado = false
			order by t.escola.nome, t.nome
			""")
	List<Turma> findArquivadasByUsuarioId(@Param("usuarioId") UUID usuarioId);

}
