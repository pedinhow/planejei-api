package br.edu.ufersa.planejei.usuario.dto;

import br.edu.ufersa.planejei.usuario.validation.SenhaValida;
import jakarta.validation.constraints.NotBlank;

/**
 * Troca de senha com confirmação da senha atual.
 */
public record SenhaRequest(
		@NotBlank(message = "O campo 'senhaAtual' é obrigatório")
		String senhaAtual,

		@NotBlank(message = "O campo 'novaSenha' é obrigatório")
		@SenhaValida(message = "A nova senha deve ter entre 8 e 72 caracteres e no máximo 72 bytes")
		String novaSenha) {
}
