package br.edu.ufersa.planejei.plano.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de criação e atualização de atividade do plano (RF020).
 *
 * <p>{@code sugestaoId} é opcional e identifica uma sugestão do catálogo.
 * A classificação {@code sugerida} é definida pelo backend: o cliente não pode
 * transformar uma atividade personalizada em sugestão.</p>
 */
public record AtividadeRequest(
		@NotBlank(message = "O campo 'descricao' é obrigatório")
		@Size(max = 2000, message = "O campo 'descricao' deve ter no máximo 2000 caracteres")
		String descricao,

		boolean avaliativa,

		String sugestaoId) {
}
