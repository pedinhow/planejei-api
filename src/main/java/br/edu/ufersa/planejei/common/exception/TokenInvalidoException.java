package br.edu.ufersa.planejei.common.exception;

/**
 * Token temporário ausente, expirado, já usado ou de finalidade diversa.
 */
public class TokenInvalidoException extends RuntimeException {

	public TokenInvalidoException(String mensagem) {
		super(mensagem);
	}

}
