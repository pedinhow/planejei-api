package br.edu.ufersa.planejei.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Solicitação de recuperação de senha (RF003).
 */
public record RecuperacaoSenhaRequest(
		@NotBlank(message = "O campo 'email' é obrigatório")
		@Email(message = "Informe um e-mail válido")
		@Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres")
		String email) {
}
