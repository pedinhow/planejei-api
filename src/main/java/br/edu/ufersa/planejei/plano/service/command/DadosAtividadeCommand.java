package br.edu.ufersa.planejei.plano.service.command;

/**
 * Dados de uma atividade do plano.
 *
 * <p>{@code sugestaoId}, quando informado, identifica a sugestão do catálogo
 * que originou a atividade. O campo {@code sugerida} é preenchido pelo serviço,
 * nunca pelo cliente.</p>
 */
public record DadosAtividadeCommand(
		String descricao,
		boolean avaliativa,
		String sugestaoId) {
}
