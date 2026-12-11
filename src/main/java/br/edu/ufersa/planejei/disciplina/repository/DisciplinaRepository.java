package br.edu.ufersa.planejei.disciplina.repository;

import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso às disciplinas.
 */
public interface DisciplinaRepository extends JpaRepository<Disciplina, UUID> {

	Optional<Disciplina> findByNomeIgnoreCase(String nome);

	boolean existsByNomeIgnoreCase(String nome);

	List<Disciplina> findAllByOrderByNomeAsc();

	/** Disciplinas disponíveis para seleção nos planos nesta versão. */
	List<Disciplina> findAllBySelecionavelTrueOrderByNomeAsc();

}
