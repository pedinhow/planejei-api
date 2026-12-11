package br.edu.ufersa.planejei.plano.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Atividade do plano de aula (RF020).
 *
 * <p>{@code sugerida} distingue as atividades dinâmicas sugeridas pelo
 * Planejei das atividades criadas pelo próprio professor;
 * {@code avaliativa} indica se a atividade vale nota/avaliação.</p>
 */
@Entity
@Table(name = "atividade")
public class Atividade extends AuditableEntity {

	@Column(nullable = false, length = 2000)
	private String descricao;

	@Column(nullable = false)
	private boolean avaliativa;

	@Column(nullable = false)
	private boolean sugerida;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "plano_de_aula_id", nullable = false)
	private PlanoDeAula planoDeAula;

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public boolean isAvaliativa() {
		return avaliativa;
	}

	public void setAvaliativa(boolean avaliativa) {
		this.avaliativa = avaliativa;
	}

	public boolean isSugerida() {
		return sugerida;
	}

	public void setSugerida(boolean sugerida) {
		this.sugerida = sugerida;
	}

	public PlanoDeAula getPlanoDeAula() {
		return planoDeAula;
	}

	public void setPlanoDeAula(PlanoDeAula planoDeAula) {
		this.planoDeAula = planoDeAula;
	}

}
