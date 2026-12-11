package br.edu.ufersa.planejei.bncc.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Objeto de conhecimento da BNCC.
 *
 * <p>Na BNCC, o objeto de conhecimento é o <strong>conteúdo</strong> a ser
 * trabalhado — não possui código. O código (ex.: {@code EF15LP01}) pertence à
 * {@link Habilidade}.</p>
 *
 * <p>Os agrupadores variam conforme a origem:</p>
 * <ul>
 *   <li>Português ({@code tipo = DISCIPLINA}): campo de atuação e prática de
 *       linguagem; exige {@code disciplina};</li>
 *   <li>Computação ({@code tipo = COMPUTACAO}): eixo; é transversal e
 *       <strong>não</strong> pertence a uma disciplina.</li>
 * </ul>
 *
 * <p>Uma habilidade pode se relacionar com mais de um objeto, por isso a
 * relação é N:N e fica do lado de {@link Habilidade}. A unicidade é garantida
 * por índices parciais no banco (um para disciplina, outro para Computação),
 * que o JPA não consegue expressar em {@code @Table}.</p>
 */
@Entity
@Table(name = "objeto_conhecimento")
public class ObjetoConhecimento extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TipoObjetoConhecimento tipo;

	@Column(nullable = false, length = 100)
	private String etapa;

	@Column(name = "campo_atuacao", length = 150)
	private String campoAtuacao;

	@Column(name = "pratica_linguagem", length = 150)
	private String praticaLinguagem;

	@Column(length = 150)
	private String eixo;

	@Column(nullable = false, length = 255)
	private String nome;

	@Column(length = 2000)
	private String descricao;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "disciplina_id")
	private Disciplina disciplina;

	/**
	 * Hierarquia do dataset bncc.dev: alguns objetos de Computação são
	 * agrupadores de outros. A coluna é aditiva (V16) e não altera a relação
	 * N:N com habilidades.
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "pai_id")
	private ObjetoConhecimento pai;

	public ObjetoConhecimento getPai() {
		return pai;
	}

	public void setPai(ObjetoConhecimento pai) {
		this.pai = pai;
	}

	public TipoObjetoConhecimento getTipo() {
		return tipo;
	}

	public void setTipo(TipoObjetoConhecimento tipo) {
		this.tipo = tipo;
	}

	public String getEtapa() {
		return etapa;
	}

	public void setEtapa(String etapa) {
		this.etapa = etapa;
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

	public String getEixo() {
		return eixo;
	}

	public void setEixo(String eixo) {
		this.eixo = eixo;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public Disciplina getDisciplina() {
		return disciplina;
	}

	public void setDisciplina(Disciplina disciplina) {
		this.disciplina = disciplina;
	}

}
