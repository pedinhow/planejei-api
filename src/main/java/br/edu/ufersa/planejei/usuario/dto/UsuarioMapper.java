package br.edu.ufersa.planejei.usuario.dto;

import br.edu.ufersa.planejei.usuario.entity.Usuario;

/**
 * Conversão de {@link Usuario} para o DTO público.
 */
public final class UsuarioMapper {

	private UsuarioMapper() {
	}

	public static UsuarioResponse toResponse(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getFotoUrl(),
				usuario.getCriadoEm(),
				usuario.getAtualizadoEm());
	}

}
