package br.edu.ufersa.planejei.plano.repository;

import br.edu.ufersa.planejei.plano.entity.Atividade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Acesso às atividades do plano.
 */
public interface AtividadeRepository extends JpaRepository<Atividade, UUID> {

	List<Atividade> findByPlanoDeAulaIdOrderByCriadoEmAsc(UUID planoDeAulaId);

	long countByPlanoDeAulaId(UUID planoDeAulaId);

	void deleteByPlanoDeAulaId(UUID planoDeAulaId);

}
