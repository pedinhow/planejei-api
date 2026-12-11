package br.edu.ufersa.planejei.usuario.entity;

import br.edu.ufersa.planejei.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Token temporário de uso único.
 *
 * <p>A entidade guarda apenas o hash SHA-256 do valor enviado por e-mail. O
 * texto puro existe somente no momento da emissão, dentro da memória da
 * requisição, e nunca aparece em resposta, log ou auditoria.</p>
 */
@Entity
@Table(name = "token_acesso")
public class TokenAcesso extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private TipoTokenAcesso tipo;

	@Column(nullable = false, unique = true, length = 64)
	private String hash;

	@Column(name = "expira_em", nullable = false)
	private Instant expiraEm;

	@Column(name = "usado_em")
	private Instant usadoEm;

	@Column(name = "novo_email", length = 255)
	private String novoEmail;

	@Column(name = "criado_em", nullable = false)
	private Instant criadoEm;

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public TipoTokenAcesso getTipo() {
		return tipo;
	}

	public void setTipo(TipoTokenAcesso tipo) {
		this.tipo = tipo;
	}

	public String getHash() {
		return hash;
	}

	public void setHash(String hash) {
		this.hash = hash;
	}

	public Instant getExpiraEm() {
		return expiraEm;
	}

	public void setExpiraEm(Instant expiraEm) {
		this.expiraEm = expiraEm;
	}

	public Instant getUsadoEm() {
		return usadoEm;
	}

	public void setUsadoEm(Instant usadoEm) {
		this.usadoEm = usadoEm;
	}

	public String getNovoEmail() {
		return novoEmail;
	}

	public void setNovoEmail(String novoEmail) {
		this.novoEmail = novoEmail;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public void setCriadoEm(Instant criadoEm) {
		this.criadoEm = criadoEm;
	}

}
