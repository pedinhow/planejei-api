package br.edu.ufersa.planejei.plano.dto;

import br.edu.ufersa.planejei.bimestre.dto.BimestreResumo;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.turma.dto.TurmaResumo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Resposta resumida de plano, usada na listagem.
 *
 * <p>Omite objetos de conhecimento e habilidades para manter a listagem leve;
 * o detalhe fica em {@link PlanoResponse}.</p>
 */
public record PlanoResumoResponse(
		UUID id,
		String titulo,
		LocalDate dataExecucao,
		Integer duracaoHorasAula,
		StatusPlanoDeAula status,
		TurmaResumo turma,
		DisciplinaResumo disciplina,
		BimestreResumo bimestre,
		Instant criadoEm,
		Instant atualizadoEm) {
}
