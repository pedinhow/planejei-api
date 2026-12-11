package br.edu.ufersa.planejei.common.exception;

/**
 * Requisição sem identificação válida do professor, ou credenciais inválidas.
 *
 * <p>No login, cobre e-mail/senha incorretos. Nas demais rotas, cobre JWT
 * ausente, expirado, malformado ou sem o identificador do usuário. O handler
 * global e os handlers de segurança respondem 401.</p>
 */
public class NaoAutenticadoException extends RuntimeException {

	public NaoAutenticadoException(String mensagem) {
		super(mensagem);
	}

}
