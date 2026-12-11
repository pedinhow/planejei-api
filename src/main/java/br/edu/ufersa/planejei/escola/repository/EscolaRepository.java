package br.edu.ufersa.planejei.escola.repository;

import br.edu.ufersa.planejei.escola.entity.Escola;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso às escolas.
 *
 * <p>Cada escola pertence a um único professor; por isso as consultas filtram
 * diretamente por {@code e.usuario.id}, sem tabela de vínculo. As listagens
 * separam ativas e arquivadas (RF005).</p>
 */
public interface EscolaRepository extends JpaRepository<Escola, UUID> {

	@Query("""
			select e from Escola e
			where e.usuario.id = :usuarioId
			  and e.arquivado = false
			order by e.nome
			""")
	List<Escola> findByUsuarioId(@Param("usuarioId") UUID usuarioId);

	@Query("""
			select e from Escola e
			where e.usuario.id = :usuarioId
			  and e.arquivado = false
			order by e.nome
			""")
	List<Escola> findByUsuarioIdAndArquivadoFalse(@Param("usuarioId") UUID usuarioId);

	@Query("""
			select e from Escola e
			where e.usuario.id = :usuarioId
			  and e.arquivado = true
			order by e.nome
			""")
	List<Escola> findByUsuarioIdAndArquivadoTrue(@Param("usuarioId") UUID usuarioId);

	@Query("""
			select e from Escola e
			where e.id = :escolaId
			  and e.usuario.id = :usuarioId
			""")
	Optional<Escola> findByIdAndUsuarioId(
			@Param("escolaId") UUID escolaId,
			@Param("usuarioId") UUID usuarioId);

}
