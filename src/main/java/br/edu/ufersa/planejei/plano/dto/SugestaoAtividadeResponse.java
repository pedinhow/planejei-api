package br.edu.ufersa.planejei.plano.dto;

/**
 * Sugestão de atividade disponível no catálogo inicial do Planejei.
 *
 * <p>São textos originais produzidos para o próprio projeto, sem autoria ou
 * licença de terceiros. A licença geral do REA ainda não foi definida
 * (pendência D12).</p>
 */
public record SugestaoAtividadeResponse(
		String id,
		String titulo,
		String descricao) {
}
