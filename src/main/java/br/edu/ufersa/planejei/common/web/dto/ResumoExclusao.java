package br.edu.ufersa.planejei.common.web.dto;

/**
 * Quantidades de registros que serão removidos em uma exclusão permanente.
 *
 * <p>O frontend usa esses números para decidir entre a confirmação simples e
 * a reforçada e para mostrar o que será apagado. O backend usa as mesmas
 * contagens para exigir confirmação explícita, sem confiar na interface.</p>
 */
public record ResumoExclusao(
		long turmas,
		long planos,
		long materiais) {

	public boolean temDependentes() {
		return turmas > 0 || planos > 0 || materiais > 0;
	}

}
