package br.edu.ufersa.planejei.usuario.dto;

import br.edu.ufersa.planejei.usuario.validation.SenhaValida;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cadastro público de professor (RF002).
 */
public record CadastroRequest(
		@NotBlank(message = "O campo 'nome' é obrigatório")
		@Size(max = 150, message = "O campo 'nome' deve ter no máximo 150 caracteres")
		String nome,

		@NotBlank(message = "O campo 'email' é obrigatório")
		@Email(message = "O campo 'email' deve ser um e-mail válido")
		@Size(max = 255, message = "O campo 'email' deve ter no máximo 255 caracteres")
		String email,

		@NotBlank(message = "O campo 'senha' é obrigatório")
		@SenhaValida(message = "A senha deve ter entre 8 e 72 caracteres e no máximo 72 bytes")
		String senha) {
}
