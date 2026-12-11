package br.edu.ufersa.planejei.common.web.dto;

import java.time.Instant;

/**
 * Resposta do endpoint de status.
 *
 * <p>É um {@code record}: o compilador gera construtor, acessores, {@code equals},
 * {@code hashCode} e {@code toString}. Usamos records para DTOs, que são imutáveis
 * por natureza; entidades JPA, por outro lado, precisam de classe.</p>
 */
public record StatusResponse(String aplicacao, String versao, Instant horario) {
}
