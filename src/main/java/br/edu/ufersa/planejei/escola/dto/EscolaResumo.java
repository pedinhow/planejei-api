package br.edu.ufersa.planejei.escola.dto;

import java.util.UUID;

/**
 * Referência resumida de escola usada nas respostas de outros módulos.
 *
 * <p>Expõe apenas id e nome: o suficiente para o cliente identificar a escola
 * sem duplicar endereço ou contato em respostas de turma e plano.</p>
 */
public record EscolaResumo(UUID id, String nome) {
}
