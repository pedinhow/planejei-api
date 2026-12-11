package br.edu.ufersa.planejei.bncc.dto;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaMapper;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Conversão das entidades da BNCC para DTOs de resposta.
 *
 * <p>Os códigos oficiais pertencem apenas à habilidade; objetos de
 * conhecimento não têm código BNCC. Os UUIDs das migrações são
 * identificadores internos do Planejei e nunca são apresentados como códigos
 * oficiais.</p>
 */
public final class BnccMapper {

	private BnccMapper() {
	}

	public static ObjetoConhecimentoResumo toResumo(ObjetoConhecimento objeto) {
		return toResumo(objeto, null, null);
	}

	/**
	 * @param anoInicial menor ano das habilidades que mobilizam o objeto, ou
	 *                   nulo quando não há vínculo
	 * @param anoFinal   maior ano das habilidades que mobilizam o objeto, ou
	 *                   nulo quando não há vínculo
	 */
	public static ObjetoConhecimentoResumo toResumo(ObjetoConhecimento objeto,
			Integer anoInicial, Integer anoFinal) {
		DisciplinaResumo disciplina = DisciplinaMapper.toResumo(objeto.getDisciplina());
		return new ObjetoConhecimentoResumo(
				objeto.getId(),
				objeto.getTipo(),
				objeto.getEtapa(),
				objeto.getNome(),
				objeto.getDescricao(),
				objeto.getEixo(),
				objeto.getCampoAtuacao(),
				objeto.getPraticaLinguagem(),
				disciplina,
				disciplina == null ? List.of() : List.of(disciplina),
				anoInicial,
				anoFinal,
				objeto.getPai() == null ? null : objeto.getPai().getId());
	}

	public static HabilidadeResumo toResumo(Habilidade habilidade) {
		List<DisciplinaResumo> disciplinas = habilidade.getObjetos().stream()
				.map(ObjetoConhecimento::getDisciplina)
				.filter(Objects::nonNull)
				.map(DisciplinaMapper::toResumo)
				.distinct()
				.sorted(Comparator.comparing(DisciplinaResumo::nome))
				.toList();
		return new HabilidadeResumo(
				habilidade.getId(),
				habilidade.getTipo(),
				habilidade.getCodigo(),
				habilidade.getDescricao(),
				habilidade.getEixo(),
				habilidade.getEtapa(),
				habilidade.getAnoInicial(),
				habilidade.getAnoFinal(),
				habilidade.getCampoAtuacao(),
				habilidade.getPraticaLinguagem(),
				disciplinas.isEmpty() ? null : disciplinas.get(0),
				disciplinas);
	}

}
