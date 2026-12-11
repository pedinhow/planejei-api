package br.edu.ufersa.planejei.turma.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/**
 * Turma de uma escola.
 *
 * <p>{@code anoSerie} é texto livre (decisão registrada): acomoda "1º ano",
 * "EJA" e outras nomenclaturas sem exigir mudança de código. {@code etapa} e
 * {@code ano} são derivados desse texto quando não informados (V19); quando
 * ficam nulos, a validação curricular do plano ignora etapa/ano da turma.</p>
 */
@Entity
@Table(name = "turma")
public class Turma extends AuditableEntity {

	@Column(nullable = false, length = 100)
	private String nome;

	@Column(name = "ano_serie", nullable = false, length = 50)
	private String anoSerie;

	/** Etapa canônica derivada de {@code anoSerie} ou informada explicitamente. */
	@Column(length = 50)
	private String etapa;

	/** Ano escolar de 1 a 9; nulo para EI e para rótulos não reconhecíveis. */
	@Column
	private Integer ano;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "escola_id", nullable = false)
	private Escola escola;

	@Column(nullable = false)
	private boolean arquivado = false;

	/**
	 * Componentes curriculares trabalhados nesta turma. A associação é
	 * opcional e apenas sugere disciplinas na criação do plano; a disciplina
	 * efetiva continua sendo um campo do plano (V6).
	 */
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "turma_disciplina",
			joinColumns = @JoinColumn(name = "turma_id"),
			inverseJoinColumns = @JoinColumn(name = "disciplina_id"))
	private Set<Disciplina> disciplinas = new HashSet<>();

	public boolean isArquivado() {
		return arquivado;
	}

	public void setArquivado(boolean arquivado) {
		this.arquivado = arquivado;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getAnoSerie() {
		return anoSerie;
	}

	public void setAnoSerie(String anoSerie) {
		this.anoSerie = anoSerie;
	}

	public String getEtapa() {
		return etapa;
	}

	public void setEtapa(String etapa) {
		this.etapa = etapa;
	}

	public Integer getAno() {
		return ano;
	}

	public void setAno(Integer ano) {
		this.ano = ano;
	}

	public Escola getEscola() {
		return escola;
	}

	public void setEscola(Escola escola) {
		this.escola = escola;
	}

	public Set<Disciplina> getDisciplinas() {
		return disciplinas;
	}

	public void setDisciplinas(Set<Disciplina> disciplinas) {
		this.disciplinas = disciplinas == null ? new HashSet<>() : disciplinas;
	}

}
