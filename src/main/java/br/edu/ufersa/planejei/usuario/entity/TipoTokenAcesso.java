package br.edu.ufersa.planejei.usuario.entity;

/**
 * Finalidade do token temporário. As finalidades são independentes: um token
 * de recuperação nunca pode confirmar e-mail, e vice-versa.
 */
public enum TipoTokenAcesso {

	RECUPERACAO_SENHA,
	CONFIRMACAO_EMAIL

}
