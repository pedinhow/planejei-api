package br.edu.ufersa.planejei.bncc.service;

import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.dto.BnccMapper;
import br.edu.ufersa.planejei.bncc.dto.HabilidadeResumo;
import br.edu.ufersa.planejei.bncc.repository.HabilidadeRepository;
import br.edu.ufersa.planejei.common.exception.ParametroInvalidoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Consultas de habilidades da BNCC.
 */
@Service
public class HabilidadeService {

	private final HabilidadeRepository habilidadeRepository;

	public HabilidadeService(HabilidadeRepository habilidadeRepository) {
		this.habilidadeRepository = habilidadeRepository;
	}

	@Transactional(readOnly = true)
	public List<Habilidade> listar(TipoObjetoConhecimento tipo, UUID objetoId,
			UUID disciplinaId, String etapa, Integer ano, String eixo) {
		validarAno(ano);
		return habilidadeRepository.buscar(tipo, objetoId, disciplinaId, etapa, ano, eixo);
	}

	@Transactional(readOnly = true)
	public List<Habilidade> listar(TipoObjetoConhecimento tipo, UUID objetoId,
			String etapa, Integer ano) {
		return listar(tipo, objetoId, null, etapa, ano, null);
	}

	@Transactional(readOnly = true)
	public List<Habilidade> listar(TipoObjetoConhecimento tipo, UUID objetoId) {
		return listar(tipo, objetoId, null, null, null, null);
	}

	@Transactional(readOnly = true)
	public Habilidade buscar(UUID id) {
		return habilidadeRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Habilidade não encontrada"));
	}

	@Transactional(readOnly = true)
	public List<HabilidadeResumo> listarRespostas(TipoObjetoConhecimento tipo, UUID objetoId,
			UUID disciplinaId, String etapa, Integer ano, String eixo) {
		return listar(tipo, objetoId, disciplinaId, etapa, ano, eixo).stream()
				.map(BnccMapper::toResumo).toList();
	}

	@Transactional(readOnly = true)
	public List<HabilidadeResumo> listarRespostas(TipoObjetoConhecimento tipo, UUID objetoId,
			String etapa, Integer ano) {
		return listarRespostas(tipo, objetoId, null, etapa, ano, null);
	}

	@Transactional(readOnly = true)
	public HabilidadeResumo buscarResposta(UUID id) {
		return BnccMapper.toResumo(buscar(id));
	}

	@Transactional(readOnly = true)
	public Set<Habilidade> buscarPorIds(Collection<UUID> ids) {
		if (ids == null || ids.isEmpty()) {
			return Set.of();
		}
		Set<UUID> distintos = new HashSet<>(ids);
		List<Habilidade> encontradas = habilidadeRepository.findAllById(distintos);
		if (encontradas.size() != distintos.size()) {
			throw new RecursoNaoEncontradoException(
					"Uma ou mais habilidades não foram encontradas");
		}
		return new HashSet<>(encontradas);
	}

	private static void validarAno(Integer ano) {
		if (ano != null && (ano < 1 || ano > 9)) {
			throw new ParametroInvalidoException(
					"Parâmetro inválido: ano (deve estar entre 1 e 9)");
		}
	}

}
