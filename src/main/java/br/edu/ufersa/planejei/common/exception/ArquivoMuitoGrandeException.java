package br.edu.ufersa.planejei.common.exception;

/**
 * Arquivo enviado acima do limite permitido.
 *
 * <p>Não estende {@link RegraDeNegocioException} porque o status HTTP é
 * {@code 413 Payload Too Large}, e não {@code 400}. O handler global converte
 * para o código {@code ARQUIVO_MUITO_GRANDE}.</p>
 */
public class ArquivoMuitoGrandeException extends RuntimeException {

	public ArquivoMuitoGrandeException(String mensagem) {
		super(mensagem);
	}

}
