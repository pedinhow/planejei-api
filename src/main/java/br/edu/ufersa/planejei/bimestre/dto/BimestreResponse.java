package br.edu.ufersa.planejei.bimestre.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Resposta de bimestre.
 */
public record BimestreResponse(
		UUID id,
		String nome,
		LocalDate dataInicio,
		LocalDate dataFim,
		boolean arquivado,
		Instant criadoEm,
		Instant atualizadoEm) {
}
