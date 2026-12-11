package br.edu.ufersa.planejei.common.exception;

/**
 * Usuário autenticado sem permissão para a operação.
 *
 * <p>Diferente de {@link RecursoNaoEncontradoException}: aqui o recurso existe,
 * mas o vínculo exigido (por exemplo, professor ↔ escola) não existe.</p>
 */
public class AcessoNegadoException extends RuntimeException {

	public AcessoNegadoException(String mensagem) {
		super(mensagem);
	}

}
