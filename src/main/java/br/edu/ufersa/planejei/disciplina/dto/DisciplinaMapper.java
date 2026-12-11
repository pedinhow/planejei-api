package br.edu.ufersa.planejei.disciplina.dto;

import br.edu.ufersa.planejei.disciplina.entity.Disciplina;

/**
 * Conversão entre entidade e DTOs de disciplina.
 */
public final class DisciplinaMapper {

	private DisciplinaMapper() {
	}

	public static DisciplinaResponse toResponse(Disciplina disciplina) {
		return new DisciplinaResponse(
				disciplina.getId(),
				disciplina.getNome(),
				disciplina.isSelecionavel(),
				disciplina.getCriadoEm(),
				disciplina.getAtualizadoEm());
	}

	public static DisciplinaResumo toResumo(Disciplina disciplina) {
		return disciplina == null
				? null
				: new DisciplinaResumo(disciplina.getId(), disciplina.getNome());
	}

}
