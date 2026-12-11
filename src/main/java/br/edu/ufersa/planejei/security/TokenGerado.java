package br.edu.ufersa.planejei.security;

import java.time.Instant;

/**
 * Token JWT emitido e o instante em que expira.
 */
public record TokenGerado(String valor, Instant expiraEm) {
}
