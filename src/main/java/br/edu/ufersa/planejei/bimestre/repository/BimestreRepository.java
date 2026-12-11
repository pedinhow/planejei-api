package br.edu.ufersa.planejei.bimestre.repository;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso aos bimestres.
 *
 * <p>O método {@code buscarVigentes} associa o plano ao bimestre pela data de
 * execução (RF007). Ele retorna uma lista porque o banco não impede bimestres
 * sobrepostos; o serviço decide o que fazer se houver mais de um.</p>
 */
public interface BimestreRepository extends JpaRepository<Bimestre, UUID> {

	List<Bimestre> findByUsuarioIdOrderByDataInicioDesc(UUID usuarioId);

	List<Bimestre> findByUsuarioIdAndArquivadoFalseOrderByDataInicioDesc(UUID usuarioId);

	Optional<Bimestre> findByIdAndUsuarioId(UUID id, UUID usuarioId);

	boolean existsByIdAndUsuarioId(UUID id, UUID usuarioId);

	@Query("""
			select b from Bimestre b
			where b.usuario.id = :usuarioId
			  and :data between b.dataInicio and b.dataFim
			order by b.dataInicio desc
			""")
	List<Bimestre> buscarVigentes(
			@Param("usuarioId") UUID usuarioId,
			@Param("data") LocalDate data);

	Page<Bimestre> findByUsuarioId(UUID usuarioId, Pageable pageable);

	@Query("""
			select count(b) > 0 from Bimestre b
			where b.usuario.id = :usuarioId
			  and b.dataInicio <= :dataFim
			  and b.dataFim >= :dataInicio
			  and (:ignorarId is null or b.id <> :ignorarId)
			""")
	boolean existeSobreposicao(
			@Param("usuarioId") UUID usuarioId,
			@Param("dataInicio") LocalDate dataInicio,
			@Param("dataFim") LocalDate dataFim,
			@Param("ignorarId") UUID ignorarId);

	/**
	 * Serializa as escritas do mesmo professor: criação, alteração e
	 * arquivamento de bimestre, além da criação/edição de plano.
	 *
	 * <p>A checagem {@code existeSobreposicao} seguida de {@code save} é um
	 * padrão check-then-act: duas requisições simultâneas podem passar pela
	 * checagem antes de qualquer uma gravar. O lock consultivo de transação do
	 * PostgreSQL resolve a corrida entre instâncias sem exigir constraint de
	 * exclusão e sem alterar o schema. O lock é liberado no commit/rollback.</p>
	 */
	@Query(value = "select pg_advisory_xact_lock(hashtext(cast(:usuarioId as text)))",
			nativeQuery = true)
	void travarPorUsuario(@Param("usuarioId") UUID usuarioId);

}
