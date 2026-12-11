package br.edu.ufersa.planejei.escola.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Escola cadastrada por um professor.
 *
 * <p>Cada escola pertence a um único professor (RF005). O Planejei trata o
 * planejamento como individual: professores diferentes podem cadastrar
 * separadamente a mesma instituição, mas não compartilham a escola.</p>
 */
@Entity
@Table(name = "escola")
public class Escola extends AuditableEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Column(nullable = false, length = 150)
	private String nome;

	@Column(length = 255)
	private String endereco;

	@Column(length = 20)
	private String telefone;

	@Column(name = "email_contato", length = 255)
	private String emailContato;

	@Column(nullable = false)
	private boolean arquivado = false;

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

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getEndereco() {
		return endereco;
	}

	public void setEndereco(String endereco) {
		this.endereco = endereco;
	}

	public String getTelefone() {
		return telefone;
	}

	public void setTelefone(String telefone) {
		this.telefone = telefone;
	}

	public String getEmailContato() {
		return emailContato;
	}

	public void setEmailContato(String emailContato) {
		this.emailContato = emailContato;
	}

}
