package br.edu.ufersa.planejei.bncc.dto;

import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;

import java.util.List;
import java.util.UUID;

/**
 * Referência de habilidade da BNCC usada no detalhe do plano.
 *
 * <p>O código e a descrição tornam o plano autocontido para leitura e
 * reutilização, sem carregar a lista de objetos associados à habilidade.
 * {@code disciplinas} reúne, sem duplicação, os componentes curriculares de
 * todos os objetos mobilizados pela habilidade; {@code disciplina} mantém o
 * primeiro deles apenas para compatibilidade. Computação é transversal e
 * aparece com lista vazia.</p>
 */
public record HabilidadeResumo(
		UUID id,
		TipoObjetoConhecimento tipo,
		String codigo,
		String descricao,
		String eixo,
		String etapa,
		Integer anoInicial,
		Integer anoFinal,
		String campoAtuacao,
		String praticaLinguagem,
		DisciplinaResumo disciplina,
		List<DisciplinaResumo> disciplinas) {
}
