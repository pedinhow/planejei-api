package br.edu.ufersa.planejei.plano.dto;

import br.edu.ufersa.planejei.plano.entity.MaterialApoio;

/**
 * Conversão de material de apoio para resposta.
 */
public final class MaterialMapper {

	private MaterialMapper() {
	}

	public static MaterialResumo toResumo(MaterialApoio material) {
		return new MaterialResumo(
				material.getId(),
				material.getNomeOriginal(),
				material.getContentType(),
				material.getTamanho(),
				material.getCriadoEm());
	}

}
