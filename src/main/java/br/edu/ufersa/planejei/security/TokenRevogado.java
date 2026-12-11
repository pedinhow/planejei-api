package br.edu.ufersa.planejei.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Identificador não reversível de um JWT invalidado antes da expiração. */
@Entity
@Table(name = "jwt_revogado")
public class TokenRevogado {

	@Id
	@Column(name = "token_hash", nullable = false, length = 64)
	private String tokenHash;

	@Column(name = "expira_em", nullable = false)
	private Instant expiraEm;

	@Column(name = "revogado_em", nullable = false, updatable = false)
	private Instant revogadoEm;

	protected TokenRevogado() {
	}

	public TokenRevogado(String tokenHash, Instant expiraEm, Instant revogadoEm) {
		this.tokenHash = tokenHash;
		this.expiraEm = expiraEm;
		this.revogadoEm = revogadoEm;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public Instant getExpiraEm() {
		return expiraEm;
	}

	public Instant getRevogadoEm() {
		return revogadoEm;
	}

}
