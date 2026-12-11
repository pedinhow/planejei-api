package br.edu.ufersa.planejei.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/** Persistência dos hashes de JWTs revogados, retidos somente até o exp original. */
public interface TokenRevogadoRepository extends JpaRepository<TokenRevogado, String> {

	boolean existsByTokenHashAndExpiraEmAfter(String tokenHash, Instant instante);

	Optional<TokenRevogado> findByTokenHash(String tokenHash);

	@Modifying
	@Query(value = """
			INSERT INTO jwt_revogado (token_hash, expira_em, revogado_em)
			VALUES (:tokenHash, :expiraEm, CURRENT_TIMESTAMP)
			ON CONFLICT (token_hash) DO UPDATE
			SET expira_em = GREATEST(jwt_revogado.expira_em, EXCLUDED.expira_em)
			""", nativeQuery = true)
	int salvarRevogacao(@Param("tokenHash") String tokenHash,
			@Param("expiraEm") Instant expiraEm);

	long deleteByExpiraEmLessThanEqual(Instant instante);

}
