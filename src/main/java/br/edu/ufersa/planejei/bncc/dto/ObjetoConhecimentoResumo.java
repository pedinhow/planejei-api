package br.edu.ufersa.planejei.bncc.dto;

import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;

import java.util.List;
import java.util.UUID;

/**
 * Referência de objeto de conhecimento da BNCC.
 *
 * <p>Usado tanto no detalhe do plano quanto no catálogo de referência. Inclui
 * os campos descritivos para que o plano continue compreensível quando
 * exportado ou reutilizado, sem exigir consultas extras à BNCC. {@code paiId}
 * preserva a hierarquia do dataset bncc.dev.</p>
 *
 * <p>{@code disciplinas} é a lista de componentes curriculares associados
 * (zero ou um, pois o modelo tem uma única coluna {@code disciplina_id};
 * Computação não tem disciplina). {@code disciplina} é mantido para
 * compatibilidade com consumidores anteriores. {@code anoInicial/anoFinal}
 * são <strong>derivados das habilidades que mobilizam o objeto</strong> — o
 * objeto de conhecimento não possui ano próprio na BNCC.</p>
 */
public record ObjetoConhecimentoResumo(
		UUID id,
		TipoObjetoConhecimento tipo,
		String etapa,
		String nome,
		String descricao,
		String eixo,
		String campoAtuacao,
		String praticaLinguagem,
		DisciplinaResumo disciplina,
		List<DisciplinaResumo> disciplinas,
		Integer anoInicial,
		Integer anoFinal,
		UUID paiId) {
}
