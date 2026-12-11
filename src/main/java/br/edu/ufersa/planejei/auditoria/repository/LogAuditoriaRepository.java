package br.edu.ufersa.planejei.auditoria.repository;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Acesso aos registros de auditoria.
 */
public interface LogAuditoriaRepository extends JpaRepository<LogAuditoria, UUID> {

	List<LogAuditoria> findByUsuarioIdOrderByCriadoEmDesc(UUID usuarioId);

	List<LogAuditoria> findByEntidadeAndEntidadeIdOrderByCriadoEmDesc(String entidade, UUID entidadeId);

	List<LogAuditoria> findByCriadoEmBetweenOrderByCriadoEmDesc(Instant inicio, Instant fim);

	/**
	 * Usado para não gravar dois encerramentos para a mesma sessão.
	 */
	boolean existsByAcaoAndEntidadeAndEntidadeId(String acao, String entidade, UUID entidadeId);

	/**
	 * Inícios de sessão do professor, do mais recente para o mais antigo.
	 * O {@code sessionId} está em {@code detalhes} e é lido pelo serviço.
	 */
	@Query(value = """
			select * from log_auditoria
			where usuario_id = :usuarioId
			  and acao = 'LOGIN'
			  and jsonb_exists(detalhes, 'sessionId')
			order by criado_em desc, id desc
			""", countQuery = """
			select count(*) from log_auditoria
			where usuario_id = :usuarioId
			  and acao = 'LOGIN'
			  and jsonb_exists(detalhes, 'sessionId')
			""", nativeQuery = true)
	Page<LogAuditoria> findLoginsByUsuario(
			@Param("usuarioId") UUID usuarioId, Pageable pageable);

	/**
	 * Encerramentos das sessões de uma página, restritos ao mesmo professor.
	 */
	@Query("""
			select l from LogAuditoria l
			where l.usuario.id = :usuarioId
			  and l.acao = 'FIM_SESSAO'
			  and l.entidade = 'Sessao'
			  and l.entidadeId in :sessoes
			""")
	List<LogAuditoria> findFinsByUsuarioAndSessoes(
			@Param("usuarioId") UUID usuarioId,
			@Param("sessoes") Collection<UUID> sessoes);

}
