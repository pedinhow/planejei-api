package br.edu.ufersa.planejei.bimestre.service.command;

import java.time.LocalDate;

/**
 * Dados de um bimestre. As datas são inclusivas.
 */
public record DadosBimestreCommand(
		String nome,
		LocalDate dataInicio,
		LocalDate dataFim) {
}
