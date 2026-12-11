package br.edu.ufersa.planejei.usuario.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Professor usuário do Planejei.
 *
 * <p>A tabela foi criada na migração {@code V1}. O campo {@code senhaHash}
 * guarda apenas o hash BCrypt; a senha em texto puro nunca é persistida.</p>
 */
@Entity
@Table(name = "usuario")
public class Usuario extends AuditableEntity {

	@Column(nullable = false, length = 150)
	private String nome;

	@Column(nullable = false, unique = true, length = 255)
	private String email;

	@Column(name = "senha_hash", nullable = false, length = 100)
	private String senhaHash;

	@Column(name = "foto_url", length = 500)
	private String fotoUrl;

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getSenhaHash() {
		return senhaHash;
	}

	public void setSenhaHash(String senhaHash) {
		this.senhaHash = senhaHash;
	}

	public String getFotoUrl() {
		return fotoUrl;
	}

	public void setFotoUrl(String fotoUrl) {
		this.fotoUrl = fotoUrl;
	}

}
