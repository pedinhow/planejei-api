package br.edu.ufersa.planejei.plano.dto;

import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.service.command.DadosAtividadeCommand;

/**
 * Conversão entre DTOs, comandos e entidades de atividade.
 */
public final class AtividadeMapper {

	private AtividadeMapper() {
	}

	public static DadosAtividadeCommand toCommand(AtividadeRequest request) {
		return new DadosAtividadeCommand(
				request.descricao(),
				request.avaliativa(),
				request.sugestaoId());
	}

	public static AtividadeResponse toResponse(Atividade atividade) {
		return new AtividadeResponse(
				atividade.getId(),
				atividade.getPlanoDeAula().getId(),
				atividade.getDescricao(),
				atividade.isAvaliativa(),
				atividade.isSugerida(),
				atividade.getCriadoEm(),
				atividade.getAtualizadoEm());
	}

}
