package br.edu.ufersa.planejei.bimestre.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Dados de criação e atualização de bimestre.
 *
 * <p>As datas são inclusivas. A sobreposição com outro bimestre do professor é
 * validada no serviço.</p>
 */
public record BimestreRequest(
		@NotBlank(message = "O campo 'nome' é obrigatório")
		@Size(max = 100, message = "O campo 'nome' deve ter no máximo 100 caracteres")
		String nome,

		@NotNull(message = "O campo 'dataInicio' é obrigatório")
		LocalDate dataInicio,

		@NotNull(message = "O campo 'dataFim' é obrigatório")
		LocalDate dataFim) {
}
