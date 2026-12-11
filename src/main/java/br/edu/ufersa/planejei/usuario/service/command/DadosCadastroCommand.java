package br.edu.ufersa.planejei.usuario.service.command;

/**
 * Dados do cadastro público de professor.
 *
 * <p>A senha chega em texto puro e é transformada em hash BCrypt pelo
 * serviço.</p>
 */
public record DadosCadastroCommand(
		String nome,
		String email,
		String senha) {
}
