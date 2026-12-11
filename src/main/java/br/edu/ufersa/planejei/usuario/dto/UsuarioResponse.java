package br.edu.ufersa.planejei.usuario.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Dados públicos do professor. Nunca inclui o hash da senha.
 */
public record UsuarioResponse(
		UUID id,
		String nome,
		String email,
		String fotoUrl,
		Instant criadoEm,
		Instant atualizadoEm) {
}
