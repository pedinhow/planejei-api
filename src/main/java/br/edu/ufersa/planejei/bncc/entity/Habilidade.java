package br.edu.ufersa.planejei.bncc.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.HashSet;
import java.util.Set;

/**
 * Habilidade da BNCC, identificada pelo código (ex.: {@code EF15LP01}).
 *
 * <p>O {@code tipo} distingue habilidade da disciplina de habilidade do
 * Complemento de Computação. Ele deve ser coerente com os objetos associados;
 * essa invariante é validada nas regras do plano quando há objetos.</p>
 *
 * <p>A relação com {@link ObjetoConhecimento} é N:N: uma habilidade pode
 * mobilizar mais de um objeto de conhecimento. A tabela de ligação não tem
 * atributos próprios, por isso usamos {@code @ManyToMany} em vez de uma
 * entidade intermediária.</p>
 */
@Entity
@Table(
		name = "habilidade",
		uniqueConstraints = @UniqueConstraint(name = "uk_habilidade_codigo", columnNames = "codigo"))
public class Habilidade extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TipoObjetoConhecimento tipo;

	@Column(nullable = false, length = 50)
	private String codigo;

	@Column(nullable = false, length = 2000)
	private String descricao;

	@Column(length = 150)
	private String eixo;

	@Column(nullable = false, length = 100)
	private String etapa;

	@Column(name = "ano_inicial")
	private Integer anoInicial;

	@Column(name = "ano_final")
	private Integer anoFinal;

	@Column(name = "campo_atuacao", length = 150)
	private String campoAtuacao;

	@Column(name = "pratica_linguagem", length = 150)
	private String praticaLinguagem;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "habilidade_objeto_conhecimento",
			joinColumns = @JoinColumn(name = "habilidade_id"),
			inverseJoinColumns = @JoinColumn(name = "objeto_conhecimento_id"))
	private Set<ObjetoConhecimento> objetos = new HashSet<>();

	public TipoObjetoConhecimento getTipo() {
		return tipo;
	}

	public void setTipo(TipoObjetoConhecimento tipo) {
		this.tipo = tipo;
	}

	public String getCodigo() {
		return codigo;
	}

	public void setCodigo(String codigo) {
		this.codigo = codigo;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public String getEixo() {
		return eixo;
	}

	public void setEixo(String eixo) {
		this.eixo = eixo;
	}

	public String getEtapa() {
		return etapa;
	}

	public void setEtapa(String etapa) {
		this.etapa = etapa;
	}

	public Integer getAnoInicial() {
		return anoInicial;
	}

	public void setAnoInicial(Integer anoInicial) {
		this.anoInicial = anoInicial;
	}

	public Integer getAnoFinal() {
		return anoFinal;
	}

	public void setAnoFinal(Integer anoFinal) {
		this.anoFinal = anoFinal;
	}

	public String getCampoAtuacao() {
		return campoAtuacao;
	}

	public void setCampoAtuacao(String campoAtuacao) {
		this.campoAtuacao = campoAtuacao;
	}

	public String getPraticaLinguagem() {
		return praticaLinguagem;
	}

	public void setPraticaLinguagem(String praticaLinguagem) {
		this.praticaLinguagem = praticaLinguagem;
	}

	public Set<ObjetoConhecimento> getObjetos() {
		return objetos;
	}

}
