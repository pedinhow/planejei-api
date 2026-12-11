package br.edu.ufersa.planejei.bncc.repository;

import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Acesso aos objetos de conhecimento.
 *
 * <p>O {@code left join} é obrigatório: objetos de Computação têm
 * {@code disciplina_id} nulo. Um caminho {@code o.disciplina.id} geraria
 * inner join e excluiria esses objetos quando o filtro de disciplina não
 * fosse informado.</p>
 *
 * <p>Os filtros combinam tipo, disciplina (componente curricular), etapa,
 * ano e eixo. Assim é possível consultar apenas Computação de um eixo, por
 * exemplo, sem trazer os demais componentes armazenados para expansão.</p>
 */
public interface ObjetoConhecimentoRepository extends JpaRepository<ObjetoConhecimento, UUID> {

	@Query("""
			select distinct o from ObjetoConhecimento o
			left join o.disciplina d
			where (:tipo is null or o.tipo = :tipo)
			  and (:disciplinaId is null or d.id = :disciplinaId)
			  and (:etapa is null or o.etapa = :etapa)
			  and (:eixo is null or o.eixo = :eixo)
			  and (:ano is null or exists (
			      select 1 from Habilidade h
			      where :ano between h.anoInicial and h.anoFinal
			        and o member of h.objetos))
			order by o.etapa, o.nome
			""")
	List<ObjetoConhecimento> buscar(
			@Param("tipo") TipoObjetoConhecimento tipo,
			@Param("disciplinaId") UUID disciplinaId,
			@Param("etapa") String etapa,
			@Param("ano") Integer ano,
			@Param("eixo") String eixo);

	default List<ObjetoConhecimento> buscar(TipoObjetoConhecimento tipo,
			UUID disciplinaId, String etapa, Integer ano) {
		return buscar(tipo, disciplinaId, etapa, ano, null);
	}

	default List<ObjetoConhecimento> buscar(TipoObjetoConhecimento tipo,
			UUID disciplinaId, String etapa) {
		return buscar(tipo, disciplinaId, etapa, null, null);
	}

	/**
	 * Faixa de anos derivada das habilidades que mobilizam cada objeto. Uma
	 * única consulta evita carregar a coleção N:N objeto por objeto no mapper.
	 * Linhas sem vínculo com habilidades não aparecem e recebem anos nulos.
	 */
	@Query(value = """
			select o.id, min(h.ano_inicial), max(h.ano_final)
			from objeto_conhecimento o
			join habilidade_objeto_conhecimento vinculo
			  on vinculo.objeto_conhecimento_id = o.id
			join habilidade h on h.id = vinculo.habilidade_id
			group by o.id
			""", nativeQuery = true)
	List<Object[]> buscarFaixasAnos();

	/**
	 * Faixa de anos de um único objeto. A agregação sem {@code GROUP BY}
	 * devolve uma linha com nulos quando o objeto não tem habilidades.
	 */
	@Query(value = """
			select min(h.ano_inicial), max(h.ano_final)
			from objeto_conhecimento o
			join habilidade_objeto_conhecimento vinculo
			  on vinculo.objeto_conhecimento_id = o.id
			join habilidade h on h.id = vinculo.habilidade_id
			where o.id = cast(:id as uuid)
			""", nativeQuery = true)
	List<Object[]> buscarFaixaAnosPorId(@Param("id") UUID id);

}
