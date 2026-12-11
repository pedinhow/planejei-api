package br.edu.ufersa.planejei.common.web.erro;

/**
 * Erro de validação de um campo específico.
 */
public record CampoErro(String campo, String mensagem) {
}
