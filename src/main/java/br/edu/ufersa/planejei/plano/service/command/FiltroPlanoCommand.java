package br.edu.ufersa.planejei.plano.service.command;

import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Filtros opcionais da listagem de planos.
 */
public record FiltroPlanoCommand(
		LocalDate dataInicio,
		LocalDate dataFim,
		UUID turmaId,
		UUID escolaId,
		UUID bimestreId,
		StatusPlanoDeAula status,
		String busca) {
}
