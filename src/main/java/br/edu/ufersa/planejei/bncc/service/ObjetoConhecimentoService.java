package br.edu.ufersa.planejei.bncc.service;

import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.dto.BnccMapper;
import br.edu.ufersa.planejei.bncc.dto.ObjetoConhecimentoResumo;
import br.edu.ufersa.planejei.bncc.repository.ObjetoConhecimentoRepository;
import br.edu.ufersa.planejei.common.exception.ParametroInvalidoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Consultas de objetos de conhecimento da BNCC.
 */
@Service
public class ObjetoConhecimentoService {

	private final ObjetoConhecimentoRepository objetoConhecimentoRepository;

	public ObjetoConhecimentoService(ObjetoConhecimentoRepository objetoConhecimentoRepository) {
		this.objetoConhecimentoRepository = objetoConhecimentoRepository;
	}

	@Transactional(readOnly = true)
	public List<ObjetoConhecimento> listar(TipoObjetoConhecimento tipo, UUID disciplinaId,
			String etapa, Integer ano, String eixo) {
		validarAno(ano);
		return objetoConhecimentoRepository.buscar(tipo, disciplinaId, etapa, ano, eixo);
	}

	@Transactional(readOnly = true)
	public List<ObjetoConhecimento> listar(TipoObjetoConhecimento tipo, UUID disciplinaId,
			String etapa, Integer ano) {
		return listar(tipo, disciplinaId, etapa, ano, null);
	}

	@Transactional(readOnly = true)
	public List<ObjetoConhecimento> listar(TipoObjetoConhecimento tipo, UUID disciplinaId,
			String etapa) {
		return listar(tipo, disciplinaId, etapa, null, null);
	}

	@Transactional(readOnly = true)
	public ObjetoConhecimento buscar(UUID id) {
		return objetoConhecimentoRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException(
						"Objeto de conhecimento não encontrado"));
	}

	@Transactional(readOnly = true)
	public List<ObjetoConhecimentoResumo> listarRespostas(TipoObjetoConhecimento tipo,
			UUID disciplinaId, String etapa, Integer ano, String eixo) {
		Map<UUID, FaixaAnos> faixas = carregarFaixasAnos();
		return listar(tipo, disciplinaId, etapa, ano, eixo).stream()
				.map(objeto -> {
					FaixaAnos faixa = faixas.get(objeto.getId());
					return BnccMapper.toResumo(objeto,
							faixa == null ? null : faixa.anoInicial(),
							faixa == null ? null : faixa.anoFinal());
				})
				.toList();
	}

	@Transactional(readOnly = true)
	public List<ObjetoConhecimentoResumo> listarRespostas(TipoObjetoConhecimento tipo,
			UUID disciplinaId, String etapa, Integer ano) {
		return listarRespostas(tipo, disciplinaId, etapa, ano, null);
	}

	@Transactional(readOnly = true)
	public ObjetoConhecimentoResumo buscarResposta(UUID id) {
		ObjetoConhecimento objeto = buscar(id);
		List<Object[]> linhas = objetoConhecimentoRepository.buscarFaixaAnosPorId(id);
		Object[] faixa = linhas.isEmpty() ? null : linhas.get(0);
		Integer anoInicial = faixa == null || faixa[0] == null
				? null : ((Number) faixa[0]).intValue();
		Integer anoFinal = faixa == null || faixa[1] == null
				? null : ((Number) faixa[1]).intValue();
		return BnccMapper.toResumo(objeto, anoInicial, anoFinal);
	}

	@Transactional(readOnly = true)
	public Set<ObjetoConhecimento> buscarPorIds(Collection<UUID> ids) {
		if (ids == null || ids.isEmpty()) {
			return Set.of();
		}
		Set<UUID> distintos = new HashSet<>(ids);
		List<ObjetoConhecimento> encontrados = objetoConhecimentoRepository.findAllById(distintos);
		if (encontrados.size() != distintos.size()) {
			throw new RecursoNaoEncontradoException(
					"Um ou mais objetos de conhecimento não foram encontrados");
		}
		return new HashSet<>(encontrados);
	}

	private static void validarAno(Integer ano) {
		if (ano != null && (ano < 1 || ano > 9)) {
			throw new ParametroInvalidoException(
					"Parâmetro inválido: ano (deve estar entre 1 e 9)");
		}
	}

	/** Anos mínimo e máximo das habilidades ligadas ao objeto. */
	private record FaixaAnos(Integer anoInicial, Integer anoFinal) {
	}

	private Map<UUID, FaixaAnos> carregarFaixasAnos() {
		Map<UUID, FaixaAnos> faixas = new HashMap<>();
		for (Object[] linha : objetoConhecimentoRepository.buscarFaixasAnos()) {
			if (linha[0] == null) {
				continue;
			}
			UUID objetoId = UUID.fromString(linha[0].toString());
			Integer inicio = linha[1] == null ? null : ((Number) linha[1]).intValue();
			Integer fim = linha[2] == null ? null : ((Number) linha[2]).intValue();
			faixas.put(objetoId, new FaixaAnos(inicio, fim));
		}
		return faixas;
	}

}
