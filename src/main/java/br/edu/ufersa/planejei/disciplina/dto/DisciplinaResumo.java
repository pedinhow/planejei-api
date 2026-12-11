package br.edu.ufersa.planejei.disciplina.dto;

import java.util.UUID;

/**
 * Referência resumida de disciplina usada nas respostas de plano.
 */
public record DisciplinaResumo(UUID id, String nome) {
}
