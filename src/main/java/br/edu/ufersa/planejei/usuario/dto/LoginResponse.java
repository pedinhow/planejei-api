package br.edu.ufersa.planejei.usuario.dto;

import java.time.Instant;

/**
 * Resposta do login: token, validade, identificador da sessão e dados do
 * professor. O {@code sessionId} é gerado a cada login e é usado para associar
 * o evento de encerramento ao de início na auditoria (RNF14).
 */
public record LoginResponse(
		String token,
		String tipo,
		Instant expiraEm,
		UsuarioResponse usuario,
		String sessionId) {
}
