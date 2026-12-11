package br.edu.ufersa.planejei.bimestre.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Período letivo (bimestre) de um professor.
 *
 * <p>{@code arquivado} é o único estado explícito: ao arquivar um bimestre, os
 * planos vinculados também são arquivados (RF009), regra implementada no
 * {@code BimestreService}. A constraint {@code ck_bimestre_datas} impede data
 * final anterior à inicial.</p>
 */
@Entity
@Table(name = "bimestre")
public class Bimestre extends AuditableEntity {

	@Column(nullable = false, length = 100)
	private String nome;

	@Column(name = "data_inicio", nullable = false)
	private LocalDate dataInicio;

	@Column(name = "data_fim", nullable = false)
	private LocalDate dataFim;

	@Column(nullable = false)
	private boolean arquivado;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public LocalDate getDataInicio() {
		return dataInicio;
	}

	public void setDataInicio(LocalDate dataInicio) {
		this.dataInicio = dataInicio;
	}

	public LocalDate getDataFim() {
		return dataFim;
	}

	public void setDataFim(LocalDate dataFim) {
		this.dataFim = dataFim;
	}

	public boolean isArquivado() {
		return arquivado;
	}

	public void setArquivado(boolean arquivado) {
		this.arquivado = arquivado;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

}
