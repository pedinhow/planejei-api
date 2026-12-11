package br.edu.ufersa.planejei.turma.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

/**
 * Dados para criar turma em uma escola.
 *
 * <p>A escola vem do caminho da requisição, por isso não aparece no corpo.
 * {@code etapa} e {@code ano} são opcionais: quando ausentes, o serviço os
 * deriva de {@code anoSerie} (V19).</p>
 */
public record NovaTurmaRequest(
		@NotBlank(message = "O campo 'nome' é obrigatório")
		@Size(max = 100, message = "O campo 'nome' deve ter no máximo 100 caracteres")
		String nome,

		@NotBlank(message = "O campo 'anoSerie' é obrigatório")
		@Size(max = 50, message = "O campo 'anoSerie' deve ter no máximo 50 caracteres")
		String anoSerie,

		@Size(max = 50, message = "O campo 'etapa' deve ter no máximo 50 caracteres")
		String etapa,

		@Min(value = 1, message = "O campo 'ano' deve estar entre 1 e 9")
		@Max(value = 9, message = "O campo 'ano' deve estar entre 1 e 9")
		Integer ano,

		/** Opcional; ausência significa turma sem disciplinas associadas. */
		Set<UUID> disciplinaIds) {
}
