package br.edu.ufersa.planejei.common.exception;

/**
 * Violação de uma regra de negócio (dados inválidos, conflito de período etc.).
 */
public class RegraDeNegocioException extends RuntimeException {

	public RegraDeNegocioException(String mensagem) {
		super(mensagem);
	}

}
