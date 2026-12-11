package br.edu.ufersa.planejei.usuario.service.command;

/**
 * Dados editáveis do perfil. E-mail e senha têm fluxo próprio.
 */
public record DadosPerfilCommand(
		String nome,
		String fotoUrl) {
}
