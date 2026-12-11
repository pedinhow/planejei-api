package br.edu.ufersa.planejei.plano.repository;

import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Acesso aos metadados dos materiais de apoio.
 */
public interface MaterialApoioRepository extends JpaRepository<MaterialApoio, UUID> {

	List<MaterialApoio> findByPlanoDeAulaIdOrderByCriadoEmAsc(UUID planoDeAulaId);

	long countByPlanoDeAulaId(UUID planoDeAulaId);

	long countByPlanoDeAulaTurmaId(UUID turmaId);

	long countByPlanoDeAulaTurmaEscolaId(UUID escolaId);

	void deleteByPlanoDeAulaId(UUID planoDeAulaId);

	/**
	 * Caminhos físicos dos materiais de todos os planos de uma escola do
	 * professor. Usado antes da exclusão permanente para agendar a remoção
	 * dos arquivos somente após o commit (RF005).
	 */
	@Query("""
			select m.caminho from MaterialApoio m
			where m.planoDeAula.turma.escola.id = :escolaId
			  and m.planoDeAula.turma.escola.usuario.id = :usuarioId
			""")
	List<String> findCaminhosDaEscola(
			@Param("escolaId") UUID escolaId,
			@Param("usuarioId") UUID usuarioId);

	@Query("""
			select m.caminho from MaterialApoio m
			where m.planoDeAula.turma.id = :turmaId
			  and m.planoDeAula.turma.escola.usuario.id = :usuarioId
			""")
	List<String> findCaminhosDaTurma(
			@Param("turmaId") UUID turmaId,
			@Param("usuarioId") UUID usuarioId);

	/** Caminhos físicos dos materiais de um plano do professor. */
	@Query("""
			select m.caminho from MaterialApoio m
			where m.planoDeAula.id = :planoId
			  and m.planoDeAula.usuario.id = :usuarioId
			""")
	List<String> findCaminhosDoPlano(
			@Param("planoId") UUID planoId,
			@Param("usuarioId") UUID usuarioId);

}
