package br.edu.ufersa.planejei.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Login com e-mail e senha (RF001).
 */
public record LoginRequest(
		@NotBlank(message = "O campo 'email' é obrigatório")
		@Email(message = "O campo 'email' deve ser um e-mail válido")
		String email,

		@NotBlank(message = "O campo 'senha' é obrigatório")
		String senha) {
}
