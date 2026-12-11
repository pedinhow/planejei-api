package br.edu.ufersa.planejei.common.exception;

/**
 * Recurso inexistente ou que não pertence ao usuário autenticado.
 *
 * <p>Do ponto de vista de segurança, os dois casos são tratados igual: não
 * revelamos se o recurso existe para outro professor.</p>
 */
public class RecursoNaoEncontradoException extends RuntimeException {

	public RecursoNaoEncontradoException(String mensagem) {
		super(mensagem);
	}

}
