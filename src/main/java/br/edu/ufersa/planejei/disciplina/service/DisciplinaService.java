package br.edu.ufersa.planejei.disciplina.service;

import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaMapper;
import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResponse;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.disciplina.repository.DisciplinaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Consultas de disciplina.
 *
 * <p>Nesta versão a disciplina é dado de referência (semeada na V4); não há
 * cadastro pela API. O serviço existe para centralizar a busca e a mensagem
 * de erro.</p>
 */
@Service
public class DisciplinaService {

	private final DisciplinaRepository disciplinaRepository;

	public DisciplinaService(DisciplinaRepository disciplinaRepository) {
		this.disciplinaRepository = disciplinaRepository;
	}

	/**
	 * Lista todas as disciplinas cadastradas. Desde a V19 os nove componentes
	 * do catálogo do Ensino Fundamental estão marcados como selecionáveis e a
	 * validação curricular cobre etapa, ano e disciplina; por isso a API
	 * continua expondo o catálogo completo.
	 */
	@Transactional(readOnly = true)
	public List<Disciplina> listar() {
		return listarTodas();
	}

	@Transactional(readOnly = true)
	public List<Disciplina> listarTodas() {
		return disciplinaRepository.findAllByOrderByNomeAsc();
	}

	@Transactional(readOnly = true)
	public Disciplina buscar(UUID id) {
		return disciplinaRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada"));
	}

	@Transactional(readOnly = true)
	public List<DisciplinaResponse> listarRespostas() {
		return listar().stream().map(DisciplinaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public DisciplinaResponse buscarResposta(UUID id) {
		return DisciplinaMapper.toResponse(buscar(id));
	}

	/** Carrega um conjunto de disciplinas por id, sem duplicatas. */
	@Transactional(readOnly = true)
	public Set<Disciplina> buscarPorIds(Collection<UUID> ids) {
		if (ids == null || ids.isEmpty()) {
			return Set.of();
		}
		if (ids.stream().anyMatch(java.util.Objects::isNull)) {
			throw new RegraDeNegocioException(
					"O campo 'disciplinaIds' não pode conter valores nulos");
		}
		Set<UUID> distintos = new HashSet<>(ids);
		List<Disciplina> encontradas = disciplinaRepository.findAllById(distintos);
		if (encontradas.size() != distintos.size()) {
			throw new RecursoNaoEncontradoException(
					"Uma ou mais disciplinas não foram encontradas");
		}
		return new HashSet<>(encontradas);
	}

}
