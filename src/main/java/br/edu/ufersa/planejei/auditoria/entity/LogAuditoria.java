package br.edu.ufersa.planejei.auditoria.entity;

import br.edu.ufersa.planejei.common.entity.BaseEntity;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Registro de auditoria das ações relevantes do sistema.
 *
 * <p>É imutável: não herda {@code AuditableEntity} porque não faz sentido
 * atualizar um log. {@code usuario} é opcional para permitir registrar
 * tentativas não autenticadas (ex.: login inválido).</p>
 *
 * <p>{@code detalhes} usa {@code JSONB}: o PostgreSQL valida o JSON e permite
 * consultar campos internos. O mapeamento com {@link JdbcTypeCode} garante que
 * o Hibernate gere/valide a coluna como {@code jsonb}, não como texto.</p>
 */
@Entity
@Table(name = "log_auditoria")
public class LogAuditoria extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "usuario_id")
	private Usuario usuario;

	@Column(nullable = false, length = 50)
	private String acao;

	@Column(nullable = false, length = 100)
	private String entidade;

	@Column(name = "entidade_id")
	private UUID entidadeId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(columnDefinition = "jsonb")
	private String detalhes;

	@Column(length = 45)
	private String ip;

	@CreationTimestamp
	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public String getAcao() {
		return acao;
	}

	public void setAcao(String acao) {
		this.acao = acao;
	}

	public String getEntidade() {
		return entidade;
	}

	public void setEntidade(String entidade) {
		this.entidade = entidade;
	}

	public UUID getEntidadeId() {
		return entidadeId;
	}

	public void setEntidadeId(UUID entidadeId) {
		this.entidadeId = entidadeId;
	}

	public String getDetalhes() {
		return detalhes;
	}

	public void setDetalhes(String detalhes) {
		this.detalhes = detalhes;
	}

	public String getIp() {
		return ip;
	}

	public void setIp(String ip) {
		this.ip = ip;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

}
