package br.edu.ufersa.planejei.common.exception;

/**
 * Falha na infraestrutura de envio de e-mail.
 */
public class FalhaEnvioEmailException extends RuntimeException {

	public FalhaEnvioEmailException(String mensagem) {
		super(mensagem);
	}

}
