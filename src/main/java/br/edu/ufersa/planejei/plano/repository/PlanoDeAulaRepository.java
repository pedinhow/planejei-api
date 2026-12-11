package br.edu.ufersa.planejei.plano.repository;

import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso aos planos de aula.
 *
 * <p>Os filtros combináveis ficam em {@link PlanoDeAulaSpecifications}; aqui
 * ficam as consultas simples e a checagem de dono.</p>
 */
public interface PlanoDeAulaRepository
		extends JpaRepository<PlanoDeAula, UUID>, JpaSpecificationExecutor<PlanoDeAula> {

	@EntityGraph(attributePaths = {"turma", "turma.escola", "disciplina", "bimestre"})
	Optional<PlanoDeAula> findByIdAndUsuarioId(UUID id, UUID usuarioId);

	boolean existsByIdAndUsuarioId(UUID id, UUID usuarioId);

	@EntityGraph(attributePaths = "bimestre")
	List<PlanoDeAula> findByUsuarioIdOrderByDataExecucaoDesc(UUID usuarioId);

	/**
	 * A listagem monta o resumo com turma/escola, disciplina e bimestre. O
	 * grafo evita uma consulta por plano (N+1) sem trazer as coleções N:N.
	 */
	@Override
	@EntityGraph(attributePaths = {"turma", "turma.escola", "disciplina", "bimestre"})
	Page<PlanoDeAula> findAll(Specification<PlanoDeAula> spec, Pageable pageable);

	long countByUsuarioId(UUID usuarioId);

	boolean existsByTurmaId(UUID turmaId);

	long countByTurmaId(UUID turmaId);

	long countByTurmaEscolaId(UUID escolaId);

	/**
	 * Planos que devem ser arquivados junto com o bimestre (RF009).
	 *
	 * <p>Inclui todos os planos explicitamente vinculados ao bimestre,
	 * independentemente da data de execução, e também os planos do professor
	 * cuja data cai no período, mas cujo vínculo está nulo (por exemplo,
	 * dados legados ou planos criados antes da associação automática por
	 * data). Sem isso, o arquivamento deixaria planos do período em aberto.</p>
	 */
	@Query("""
			select p from PlanoDeAula p
			where p.usuario.id = :usuarioId
			  and (p.bimestre.id = :bimestreId
			       or (p.bimestre is null
			           and p.dataExecucao between :dataInicio and :dataFim))
			""")
	List<PlanoDeAula> findParaArquivar(
			@Param("usuarioId") UUID usuarioId,
			@Param("bimestreId") UUID bimestreId,
			@Param("dataInicio") LocalDate dataInicio,
			@Param("dataFim") LocalDate dataFim);

}
