package br.edu.ufersa.planejei.plano.dto;

import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Dados de criação e atualização de plano de aula.
 *
 * <p>{@code bimestreId} é opcional: quando ausente, o serviço procura o
 * bimestre vigente pela {@code dataExecucao}. {@code status} nulo vira
 * {@code RASCUNHO} na criação e mantém o status atual na atualização. O status
 * {@code ARQUIVADO} só é obtido pela operação de arquivar.</p>
 */
public record PlanoRequest(
		@NotBlank(message = "O campo 'titulo' é obrigatório")
		@Size(max = 150, message = "O campo 'titulo' deve ter no máximo 150 caracteres")
		String titulo,

		@Size(max = 2000, message = "O campo 'objetivo' deve ter no máximo 2000 caracteres")
		String objetivo,

		@Size(max = 2000, message = "O campo 'metodologia' deve ter no máximo 2000 caracteres")
		String metodologia,

		@Size(max = 2000, message = "O campo 'recursosTecnologicos' deve ter no máximo 2000 caracteres")
		String recursosTecnologicos,

		@Size(max = 2000, message = "O campo 'materiaisDidaticos' deve ter no máximo 2000 caracteres")
		String materiaisDidaticos,

		@Size(max = 2000, message = "O campo 'referencias' deve ter no máximo 2000 caracteres")
		String referencias,

		@NotNull(message = "O campo 'dataExecucao' é obrigatório")
		LocalDate dataExecucao,

		@Positive(message = "O campo 'duracaoHorasAula' deve ser maior que zero")
		Integer duracaoHorasAula,

		StatusPlanoDeAula status,

		@NotNull(message = "O campo 'turmaId' é obrigatório")
		UUID turmaId,

		@NotNull(message = "O campo 'disciplinaId' é obrigatório")
		UUID disciplinaId,

		UUID bimestreId,

		Set<UUID> objetosConhecimentoIds,

		Set<UUID> habilidadesIds) {
}
