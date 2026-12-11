package br.edu.ufersa.planejei.escola.dto;

import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;

/**
 * Conversão entre DTOs, comandos e entidades de escola.
 */
public final class EscolaMapper {

	private EscolaMapper() {
	}

	public static DadosEscolaCommand toCommand(EscolaRequest request) {
		return new DadosEscolaCommand(
				request.nome(),
				request.endereco(),
				request.telefone(),
				request.emailContato());
	}

	public static EscolaResponse toResponse(Escola escola) {
		return new EscolaResponse(
				escola.getId(),
				escola.getNome(),
				escola.getEndereco(),
				escola.getTelefone(),
				escola.getEmailContato(),
				escola.isArquivado(),
				escola.getCriadoEm(),
				escola.getAtualizadoEm());
	}

	public static EscolaResumo toResumo(Escola escola) {
		return new EscolaResumo(escola.getId(), escola.getNome());
	}

}
