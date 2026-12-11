package br.edu.ufersa.planejei.bimestre.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Referência resumida de bimestre usada nas respostas de plano.
 */
public record BimestreResumo(
		UUID id,
		String nome,
		LocalDate dataInicio,
		LocalDate dataFim) {
}
