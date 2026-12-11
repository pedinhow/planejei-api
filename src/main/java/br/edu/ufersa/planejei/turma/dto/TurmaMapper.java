package br.edu.ufersa.planejei.turma.dto;

import br.edu.ufersa.planejei.disciplina.dto.DisciplinaMapper;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResumo;
import br.edu.ufersa.planejei.escola.dto.EscolaMapper;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.command.DadosTurmaCommand;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Conversão entre DTOs, comandos e entidades de turma.
 */
public final class TurmaMapper {

	private TurmaMapper() {
	}

	public static DadosTurmaCommand toCommand(NovaTurmaRequest request, UUID escolaId) {
		return new DadosTurmaCommand(request.nome(), request.anoSerie(), request.etapa(),
				request.ano(), escolaId, request.disciplinaIds());
	}

	public static DadosTurmaCommand toCommand(TurmaRequest request) {
		return new DadosTurmaCommand(request.nome(), request.anoSerie(), request.etapa(),
				request.ano(), request.escolaId(), request.disciplinaIds());
	}

	public static TurmaResponse toResponse(Turma turma) {
		List<DisciplinaResumo> disciplinas = turma.getDisciplinas().stream()
				.map(DisciplinaMapper::toResumo)
				.sorted(Comparator.comparing(DisciplinaResumo::nome))
				.toList();
		return new TurmaResponse(
				turma.getId(),
				turma.getNome(),
				turma.getAnoSerie(),
				turma.getEtapa(),
				turma.getAno(),
				EscolaMapper.toResumo(turma.getEscola()),
				disciplinas,
				turma.isArquivado(),
				turma.getCriadoEm(),
				turma.getAtualizadoEm());
	}

	public static TurmaResumo toResumo(Turma turma) {
		return new TurmaResumo(
				turma.getId(),
				turma.getNome(),
				turma.getAnoSerie(),
				EscolaMapper.toResumo(turma.getEscola()));
	}

}
