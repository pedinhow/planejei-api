package br.edu.ufersa.planejei.turma.dto;

import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;
import br.edu.ufersa.planejei.escola.dto.EscolaResumo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Resposta de turma.
 */
public record TurmaResponse(
		UUID id,
		String nome,
		String anoSerie,
		String etapa,
		Integer ano,
		EscolaResumo escola,
		List<DisciplinaResumo> disciplinas,
		boolean arquivado,
		Instant criadoEm,
		Instant atualizadoEm) {
}
