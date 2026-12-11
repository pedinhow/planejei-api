package br.edu.ufersa.planejei.plano.dto;

import br.edu.ufersa.planejei.bimestre.dto.BimestreResumo;
import br.edu.ufersa.planejei.bncc.dto.HabilidadeResumo;
import br.edu.ufersa.planejei.bncc.dto.ObjetoConhecimentoResumo;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.turma.dto.TurmaResumo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Resposta completa de plano de aula.
 *
 * <p>É autocontida: reúne conteúdo, BNCC, turma/escola e bimestre para que o
 * plano possa ser lido, exportado ou recriado sem consultas adicionais. Não
 * expõe o professor dono nem dados internos de armazenamento.</p>
 */
public record PlanoResponse(
		UUID id,
		String titulo,
		String objetivo,
		String metodologia,
		String recursosTecnologicos,
		String materiaisDidaticos,
		String referencias,
		LocalDate dataExecucao,
		Integer duracaoHorasAula,
		StatusPlanoDeAula status,
		TurmaResumo turma,
		DisciplinaResumo disciplina,
		BimestreResumo bimestre,
		List<ObjetoConhecimentoResumo> objetosConhecimento,
		List<HabilidadeResumo> habilidades,
		List<AtividadeResponse> atividades,
		List<MaterialResumo> materiais,
		Instant criadoEm,
		Instant atualizadoEm) {
}
