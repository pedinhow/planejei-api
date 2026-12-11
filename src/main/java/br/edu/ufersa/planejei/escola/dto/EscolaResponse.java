package br.edu.ufersa.planejei.escola.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta de escola.
 */
public record EscolaResponse(
		UUID id,
		String nome,
		String endereco,
		String telefone,
		String emailContato,
		boolean arquivado,
		Instant criadoEm,
		Instant atualizadoEm) {
}
