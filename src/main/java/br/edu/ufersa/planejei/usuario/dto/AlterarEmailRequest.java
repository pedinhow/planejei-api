package br.edu.ufersa.planejei.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Solicitação de alteração de e-mail (RF004).
 */
public record AlterarEmailRequest(
		@NotBlank(message = "O campo 'novoEmail' é obrigatório")
		@Email(message = "Informe um e-mail válido")
		@Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres")
		String novoEmail) {
}
