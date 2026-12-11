package br.edu.ufersa.planejei.bncc.repository;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Acesso às habilidades.
 *
 * <p>{@code distinct} evita repetir a habilidade quando ela se relaciona com
 * mais de um objeto e o filtro usa o join. O {@code left join} preserva
 * habilidades sem objeto associado (objetivos de Computação da Educação
 * Infantil, por exemplo).</p>
 */
public interface HabilidadeRepository extends JpaRepository<Habilidade, UUID> {

	Optional<Habilidade> findByCodigo(String codigo);

	boolean existsByCodigo(String codigo);

	@EntityGraph(attributePaths = {"objetos", "objetos.disciplina"})
	@Override
	Optional<Habilidade> findById(UUID id);

	@EntityGraph(attributePaths = {"objetos", "objetos.disciplina"})
	@Query("""
			select distinct h from Habilidade h
			left join h.objetos o
			left join o.disciplina d
			where (:tipo is null or h.tipo = :tipo)
			  and (:objetoId is null or o.id = :objetoId)
			  and (:disciplinaId is null or d.id = :disciplinaId)
			  and (:etapa is null or h.etapa = :etapa)
			  and (:eixo is null or h.eixo = :eixo)
			  and (:ano is null or (h.anoInicial <= :ano and h.anoFinal >= :ano))
			order by h.codigo
			""")
	List<Habilidade> buscar(
			@Param("tipo") TipoObjetoConhecimento tipo,
			@Param("objetoId") UUID objetoId,
			@Param("disciplinaId") UUID disciplinaId,
			@Param("etapa") String etapa,
			@Param("ano") Integer ano,
			@Param("eixo") String eixo);

	default List<Habilidade> buscar(TipoObjetoConhecimento tipo, UUID objetoId,
			String etapa, Integer ano) {
		return buscar(tipo, objetoId, null, etapa, ano, null);
	}

	default List<Habilidade> buscar(TipoObjetoConhecimento tipo, UUID objetoId) {
		return buscar(tipo, objetoId, null, null, null, null);
	}

}
