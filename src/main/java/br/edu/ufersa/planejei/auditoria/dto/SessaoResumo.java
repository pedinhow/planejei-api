package br.edu.ufersa.planejei.auditoria.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Sessão reconstruída a partir dos eventos {@code LOGIN} e {@code FIM_SESSAO}.
 *
 * <p>{@code duracaoSegundos} é preenchido somente quando há início e
 * encerramento correspondentes e os timestamps são coerentes. Sessões sem
 * {@code FIM_SESSAO} permanecem com {@code fim} e {@code duracaoSegundos}
 * nulos — nenhum horário é inventado.</p>
 */
public record SessaoResumo(
		UUID sessionId,
		Instant inicio,
		Instant fim,
		Long duracaoSegundos,
		String situacao) {
}
