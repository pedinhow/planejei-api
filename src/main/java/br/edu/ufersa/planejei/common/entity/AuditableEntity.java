package br.edu.ufersa.planejei.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * Entidade com auditoria temporal.
 *
 * <p>{@code @CreationTimestamp} e {@code @UpdateTimestamp} fazem o Hibernate
 * preencher as datas sem precisar de listeners ou de código no serviço. As
 * colunas usam {@code TIMESTAMPTZ} no PostgreSQL, ou seja, guardam o instante
 * em UTC independentemente do fuso do servidor.</p>
 */
@MappedSuperclass
public abstract class AuditableEntity extends BaseEntity {

	@CreationTimestamp
	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	@UpdateTimestamp
	@Column(name = "atualizado_em", nullable = false)
	private Instant atualizadoEm;

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public Instant getAtualizadoEm() {
		return atualizadoEm;
	}

}
