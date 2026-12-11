package br.edu.ufersa.planejei.usuario.dto;

/**
 * Endereço aguardando confirmação, ou vazio quando não há solicitação ativa.
 */
public record EmailPendenteResponse(String email) {
}
