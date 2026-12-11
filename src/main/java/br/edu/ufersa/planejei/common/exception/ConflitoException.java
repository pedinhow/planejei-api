package br.edu.ufersa.planejei.common.exception;

/**
 * Conflito entre a operação e o estado atual do recurso.
 *
 * <p>Exemplos: tentar alterar um plano arquivado, criar um bimestre que se
 * sobrepõe a outro ou remover uma escola que ainda possui turmas. Estende
 * {@link RegraDeNegocioException} para que o código existente que já trata
 * regra de negócio continue funcionando; o handler global diferencia as duas
 * situações pelo tipo concreto.</p>
 */
public class ConflitoException extends RegraDeNegocioException {

	public ConflitoException(String mensagem) {
		super(mensagem);
	}

}
