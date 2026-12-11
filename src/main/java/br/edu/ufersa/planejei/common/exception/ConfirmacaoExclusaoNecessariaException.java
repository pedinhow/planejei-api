package br.edu.ufersa.planejei.common.exception;

/**
 * Exclusão com dependentes foi tentada sem confirmação explícita.
 */
public class ConfirmacaoExclusaoNecessariaException extends RuntimeException {

	public ConfirmacaoExclusaoNecessariaException(String mensagem) {
		super(mensagem);
	}

}
