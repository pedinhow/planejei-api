package br.edu.ufersa.planejei.common.web.dto;

/**
 * Confirmação explícita exigida pelo backend para exclusões com dependentes.
 *
 * <p>O campo não é inferido da confirmação visual do frontend: sem
 * {@code confirmado = true}, a exclusão com qualquer registro associado é
 * recusada com o código {@code CONFIRMACAO_EXCLUSAO_OBRIGATORIA}.</p>
 */
public record ConfirmacaoExclusaoRequest(boolean confirmado) {
}
