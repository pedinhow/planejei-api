package br.edu.ufersa.planejei.common.web.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Página de resposta da API.
 *
 * <p>Não expõe {@code PageImpl} diretamente: o formato fica estável e
 * independente do Spring Data.</p>
 */
public record PaginaResponse<T>(
		List<T> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static <T> PaginaResponse<T> de(Page<T> pagina) {
		return new PaginaResponse<>(
				List.copyOf(pagina.getContent()),
				pagina.getNumber(),
				pagina.getSize(),
				pagina.getTotalElements(),
				pagina.getTotalPages());
	}

}
