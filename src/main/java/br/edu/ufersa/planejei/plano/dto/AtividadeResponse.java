package br.edu.ufersa.planejei.plano.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta de atividade do plano.
 *
 * <p>Inclui o {@code planoId} para que a atividade continue identificável fora
 * do caminho aninhado em que foi criada.</p>
 */
public record AtividadeResponse(
		UUID id,
		UUID planoId,
		String descricao,
		boolean avaliativa,
		boolean sugerida,
		Instant criadoEm,
		Instant atualizadoEm) {
}
