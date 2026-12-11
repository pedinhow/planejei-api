package br.edu.ufersa.planejei.plano.service.command;

import java.io.InputStream;

/**
 * Dados de um arquivo a ser anexado ao plano.
 *
 * <p>Desacopla o serviço do {@code MultipartFile}: o controller abre o stream e
 * o serviço apenas grava. O stream é fechado pelo serviço depois do uso.</p>
 */
public record DadosMaterialCommand(
		String nomeOriginal,
		String contentType,
		long tamanho,
		InputStream conteudo) {
}
