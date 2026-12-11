package br.edu.ufersa.planejei.plano.service.command;

import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Dados completos de um plano de aula (criação e atualização).
 *
 * <p>{@code bimestreId} nulo faz o serviço procurar o bimestre vigente pela
 * {@code dataExecucao}. {@code status} nulo vira {@code RASCUNHO} na criação e
 * mantém o status atual na atualização.</p>
 */
public record DadosPlanoCommand(
		String titulo,
		String objetivo,
		String metodologia,
		String recursosTecnologicos,
		String materiaisDidaticos,
		String referencias,
		LocalDate dataExecucao,
		Integer duracaoHorasAula,
		StatusPlanoDeAula status,
		UUID turmaId,
		UUID disciplinaId,
		UUID bimestreId,
		Set<UUID> objetosConhecimentoIds,
		Set<UUID> habilidadesIds) {
}
