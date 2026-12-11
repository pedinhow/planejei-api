package br.edu.ufersa.planejei.disciplina.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta de disciplina.
 *
 * <p>Disciplina é dado de referência semeado; a API expõe apenas leitura nesta
 * etapa.</p>
 */
public record DisciplinaResponse(
		UUID id,
		String nome,
		boolean selecionavel,
		Instant criadoEm,
		Instant atualizadoEm) {
}
