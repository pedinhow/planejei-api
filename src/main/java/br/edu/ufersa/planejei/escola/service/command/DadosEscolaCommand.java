package br.edu.ufersa.planejei.escola.service.command;

/**
 * Dados cadastrais de uma escola.
 */
public record DadosEscolaCommand(
		String nome,
		String endereco,
		String telefone,
		String emailContato) {
}
