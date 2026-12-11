package br.edu.ufersa.planejei.plano.entity;

/**
 * Situação do plano de aula.
 *
 * <p>{@code RASCUNHO} permite salvar um plano incompleto (RF023);
 * {@code CONCLUIDO} indica plano finalizado; {@code ARQUIVADO} é aplicado
 * quando o professor arquiva o plano (RF021) ou o bimestre (RF009).</p>
 */
public enum StatusPlanoDeAula {

	RASCUNHO,
	CONCLUIDO,
	ARQUIVADO

}
