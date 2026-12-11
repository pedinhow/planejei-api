package br.edu.ufersa.planejei.turma.dto;

import br.edu.ufersa.planejei.escola.dto.EscolaResumo;

import java.util.UUID;

/**
 * Referência resumida de turma usada nas respostas de plano.
 */
public record TurmaResumo(
		UUID id,
		String nome,
		String anoSerie,
		EscolaResumo escola) {
}
