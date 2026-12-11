package br.edu.ufersa.planejei.plano.dto;

import br.edu.ufersa.planejei.bimestre.dto.BimestreMapper;
import br.edu.ufersa.planejei.bncc.dto.BnccMapper;
import br.edu.ufersa.planejei.bncc.dto.HabilidadeResumo;
import br.edu.ufersa.planejei.bncc.dto.ObjetoConhecimentoResumo;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaMapper;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.service.command.DadosPlanoCommand;
import br.edu.ufersa.planejei.turma.dto.TurmaMapper;

import java.util.Comparator;
import java.util.List;

/**
 * Conversão entre DTOs, comandos e entidades de plano de aula.
 *
 * <p>As coleções são ordenadas por nome/código para que a resposta seja
 * estável, independentemente da ordem do {@code HashSet} da entidade.</p>
 */
public final class PlanoMapper {

	private PlanoMapper() {
	}

	public static DadosPlanoCommand toCommand(PlanoRequest request) {
		return new DadosPlanoCommand(
				request.titulo(),
				request.objetivo(),
				request.metodologia(),
				request.recursosTecnologicos(),
				request.materiaisDidaticos(),
				request.referencias(),
				request.dataExecucao(),
				request.duracaoHorasAula(),
				request.status(),
				request.turmaId(),
				request.disciplinaId(),
				request.bimestreId(),
				request.objetosConhecimentoIds(),
				request.habilidadesIds());
	}

	public static PlanoResumoResponse toResumo(PlanoDeAula plano) {
		return new PlanoResumoResponse(
				plano.getId(),
				plano.getTitulo(),
				plano.getDataExecucao(),
				plano.getDuracaoHorasAula(),
				plano.getStatus(),
				TurmaMapper.toResumo(plano.getTurma()),
				DisciplinaMapper.toResumo(plano.getDisciplina()),
				plano.getBimestre() == null ? null : BimestreMapper.toResumo(plano.getBimestre()),
				plano.getCriadoEm(),
				plano.getAtualizadoEm());
	}

	public static PlanoResponse toResponse(PlanoDeAula plano) {
		List<ObjetoConhecimentoResumo> objetos = plano.getObjetosConhecimento().stream()
				.map(BnccMapper::toResumo)
				.sorted(Comparator.comparing(ObjetoConhecimentoResumo::nome))
				.toList();
		List<HabilidadeResumo> habilidades = plano.getHabilidades().stream()
				.map(BnccMapper::toResumo)
				.sorted(Comparator.comparing(HabilidadeResumo::codigo))
				.toList();
		List<AtividadeResponse> atividades = plano.getAtividades().stream()
				.map(AtividadeMapper::toResponse)
				.toList();
		List<MaterialResumo> materiais = plano.getMateriais().stream()
				.map(MaterialMapper::toResumo)
				.toList();

		return new PlanoResponse(
				plano.getId(),
				plano.getTitulo(),
				plano.getObjetivo(),
				plano.getMetodologia(),
				plano.getRecursosTecnologicos(),
				plano.getMateriaisDidaticos(),
				plano.getReferencias(),
				plano.getDataExecucao(),
				plano.getDuracaoHorasAula(),
				plano.getStatus(),
				TurmaMapper.toResumo(plano.getTurma()),
				DisciplinaMapper.toResumo(plano.getDisciplina()),
				plano.getBimestre() == null ? null : BimestreMapper.toResumo(plano.getBimestre()),
				objetos,
				habilidades,
				atividades,
				materiais,
				plano.getCriadoEm(),
				plano.getAtualizadoEm());
	}

}
