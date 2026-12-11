package br.edu.ufersa.planejei.plano.entity;

import br.edu.ufersa.planejei.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Metadado de um arquivo anexado ao plano de aula (RF022).
 *
 * <p>O arquivo em si não é guardado no banco: {@code caminho} aponta para o
 * {@code ArmazenamentoArquivos} (disco local por padrão, com troca possível
 * por outro destino). Por isso esta entidade tem apenas {@code criadoEm} e não
 * herda {@code AuditableEntity}: o metadado de upload não é editado.</p>
 */
@Entity
@Table(name = "material_apoio")
public class MaterialApoio extends BaseEntity {

	@Column(name = "nome_original", nullable = false, length = 255)
	private String nomeOriginal;

	@Column(name = "content_type", nullable = false, length = 100)
	private String contentType;

	@Column(nullable = false)
	private long tamanho;

	@Column(nullable = false, length = 500)
	private String caminho;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "plano_de_aula_id", nullable = false)
	private PlanoDeAula planoDeAula;

	@CreationTimestamp
	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	public String getNomeOriginal() {
		return nomeOriginal;
	}

	public void setNomeOriginal(String nomeOriginal) {
		this.nomeOriginal = nomeOriginal;
	}

	public String getContentType() {
		return contentType;
	}

	public void setContentType(String contentType) {
		this.contentType = contentType;
	}

	public long getTamanho() {
		return tamanho;
	}

	public void setTamanho(long tamanho) {
		this.tamanho = tamanho;
	}

	public String getCaminho() {
		return caminho;
	}

	public void setCaminho(String caminho) {
		this.caminho = caminho;
	}

	public PlanoDeAula getPlanoDeAula() {
		return planoDeAula;
	}

	public void setPlanoDeAula(PlanoDeAula planoDeAula) {
		this.planoDeAula = planoDeAula;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

}
