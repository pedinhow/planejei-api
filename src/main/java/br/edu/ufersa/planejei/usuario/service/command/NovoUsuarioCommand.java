package br.edu.ufersa.planejei.usuario.service.command;

/**
 * Dados para criação de usuário.
 *
 * <p>{@code senhaHash} já deve chegar como hash. A geração do BCrypt fica no
 * controller de autenticação; assim o serviço não depende de segurança para
 * ser testado.</p>
 */
public record NovoUsuarioCommand(
		String nome,
		String email,
		String senhaHash,
		String fotoUrl) {
}
