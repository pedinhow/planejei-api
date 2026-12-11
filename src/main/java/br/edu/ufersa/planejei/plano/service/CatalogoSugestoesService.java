package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.plano.dto.SugestaoAtividadeResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.List;

/**
 * Catálogo de sugestões de atividades (RF020).
 *
 * <p>Somente leitura: as sugestões vêm de um arquivo de recursos e não são
 * editáveis pela API. Não há tabela, hierarquia, BNCC ou curadoria por disciplina:
 * a decisão foi manter o conjunto inicial simples e opcional.</p>
 */
@Service
public class CatalogoSugestoesService {

	/**
	 * Envelope do arquivo de recursos.
	 */
	record Catalogo(List<SugestaoAtividadeResponse> sugestoes) {
	}

	private final JsonMapper jsonMapper;
	private List<SugestaoAtividadeResponse> sugestoes = List.of();

	public CatalogoSugestoesService(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@PostConstruct
	void carregar() {
		try (InputStream entrada = new ClassPathResource("atividades-sugeridas.json")
				.getInputStream()) {
			Catalogo catalogo = jsonMapper.readValue(entrada, Catalogo.class);
			sugestoes = List.copyOf(catalogo.sugestoes());
		} catch (Exception ex) {
			throw new IllegalStateException(
					"Não foi possível carregar o catálogo de sugestões de atividades", ex);
		}
	}

	@Transactional(readOnly = true)
	public List<SugestaoAtividadeResponse> listar() {
		return sugestoes;
	}

	public SugestaoAtividadeResponse buscar(String id) {
		return sugestoes.stream()
				.filter(sugestao -> sugestao.id().equals(id))
				.findFirst()
				.orElseThrow(() -> new RecursoNaoEncontradoException(
						"Sugestão de atividade não encontrada"));
	}

}
