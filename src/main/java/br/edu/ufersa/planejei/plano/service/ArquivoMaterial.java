package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import org.springframework.core.io.Resource;

/**
 * Resultado do download: metadados para os headers e o conteúdo para o corpo.
 */
public record ArquivoMaterial(MaterialApoio material, Resource conteudo) {
}
