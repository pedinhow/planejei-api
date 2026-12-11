package br.edu.ufersa.planejei.common.exception;

/**
 * Parâmetro de consulta inválido (faixa, formato ou combinação).
 *
 * <p>Diferente de {@link RegraDeNegocioException}, o problema está no valor
 * enviado na requisição, e não no estado do domínio. O handler global converte
 * para o código {@code PARAMETRO_INVALIDO}.</p>
 */
public class ParametroInvalidoException extends RuntimeException {

	public ParametroInvalidoException(String mensagem) {
		super(mensagem);
	}

}
