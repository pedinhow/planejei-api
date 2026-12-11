package br.edu.ufersa.planejei.plano.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadados públicos de um material de apoio.
 *
 * <p>O conteúdo não é exposto aqui: o download tem endpoint próprio, protegido
 * pelo mesmo dono do plano.</p>
 */
public record MaterialResumo(
		UUID id,
		String nomeOriginal,
		String contentType,
		long tamanho,
		Instant criadoEm) {
}
