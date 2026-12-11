package br.edu.ufersa.planejei.usuario.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Confirmação do novo endereço a partir do token enviado por e-mail (RF004).
 */
public record ConfirmarEmailRequest(
		@NotBlank(message = "O campo 'token' é obrigatório")
		String token) {
}
