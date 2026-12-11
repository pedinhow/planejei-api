package br.edu.ufersa.planejei.usuario.repository;

import br.edu.ufersa.planejei.usuario.entity.TipoTokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.TokenAcesso;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso aos tokens temporários.
 */
public interface TokenAcessoRepository extends JpaRepository<TokenAcesso, UUID> {

	/**
	 * O lock pessimista serializa o consumo: duas requisições concorrentes com
	 * o mesmo token não podem ambas considerá-lo válido.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from TokenAcesso t where t.hash = :hash")
	Optional<TokenAcesso> findByHash(@Param("hash") String hash);

	@Query("""
			select t from TokenAcesso t
			where t.usuario.id = :usuarioId
			  and t.tipo = :tipo
			  and t.usadoEm is null
			order by t.criadoEm desc
			""")
	List<TokenAcesso> findVigentes(
			@Param("usuarioId") UUID usuarioId,
			@Param("tipo") TipoTokenAcesso tipo);

}
