package br.edu.ufersa.planejei.usuario.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Identificador da sessão que o professor deseja encerrar.
 *
 * <p>O usuário nunca é informado no corpo: ele vem do JWT autenticado.</p>
 */
public record LogoutRequest(
		@NotNull(message = "Informe o identificador da sessão")
		UUID sessionId) {
}
