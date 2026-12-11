package br.edu.ufersa.planejei.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Atualização do perfil (RF004). O e-mail tem fluxo próprio e não é alterado
 * aqui.
 */
public record PerfilRequest(
		@NotBlank(message = "O campo 'nome' é obrigatório")
		@Size(max = 150, message = "O campo 'nome' deve ter no máximo 150 caracteres")
		String nome,

		@Size(max = 500, message = "O campo 'fotoUrl' deve ter no máximo 500 caracteres")
		String fotoUrl) {
}
