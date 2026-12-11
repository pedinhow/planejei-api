package br.edu.ufersa.planejei.usuario.dto;

import br.edu.ufersa.planejei.usuario.validation.SenhaValida;
import jakarta.validation.constraints.NotBlank;

/**
 * Redefinição de senha a partir de token temporário (RF003).
 */
public record RedefinirSenhaRequest(
		@NotBlank(message = "O campo 'token' é obrigatório")
		String token,

		@NotBlank(message = "O campo 'novaSenha' é obrigatório")
		@SenhaValida(message = "A nova senha deve ter entre 8 e 72 caracteres e no máximo 72 bytes")
		String novaSenha) {
}
