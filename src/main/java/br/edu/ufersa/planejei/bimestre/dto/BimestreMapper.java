package br.edu.ufersa.planejei.bimestre.dto;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.command.DadosBimestreCommand;

/**
 * Conversão entre DTOs, comandos e entidades de bimestre.
 */
public final class BimestreMapper {

	private BimestreMapper() {
	}

	public static DadosBimestreCommand toCommand(BimestreRequest request) {
		return new DadosBimestreCommand(request.nome(), request.dataInicio(), request.dataFim());
	}

	public static BimestreResponse toResponse(Bimestre bimestre) {
		return new BimestreResponse(
				bimestre.getId(),
				bimestre.getNome(),
				bimestre.getDataInicio(),
				bimestre.getDataFim(),
				bimestre.isArquivado(),
				bimestre.getCriadoEm(),
				bimestre.getAtualizadoEm());
	}

	public static BimestreResumo toResumo(Bimestre bimestre) {
		return new BimestreResumo(
				bimestre.getId(),
				bimestre.getNome(),
				bimestre.getDataInicio(),
				bimestre.getDataFim());
	}

}
