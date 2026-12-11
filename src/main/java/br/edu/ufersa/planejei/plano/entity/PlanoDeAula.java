package br.edu.ufersa.planejei.plano.entity;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Plano de aula do professor.
 *
 * <p>A escola não é armazenada aqui: ela é obtida pela turma
 * ({@link Turma#getEscola()}). Guardar as duas permitiria um plano apontar
 * para escola diferente da turma, sem forma simples de impedir no banco.</p>
 *
 * <p>O vínculo com o bimestre é opcional no banco. A associação por data de
 * execução (RF007) e o arquivamento em cascata (RF009) são regras do
 * {@code PlanoDeAulaService} e do {@code BimestreService}.</p>
 *
 * <p>Objetos de conhecimento e habilidades são N:N: o professor pode escolher
 * vários de cada, tanto da disciplina quanto da Computação. A distinção entre
 * as áreas vem do campo {@code tipo} das entidades da BNCC.</p>
 */
@Entity
@Table(name = "plano_de_aula")
public class PlanoDeAula extends AuditableEntity {

	@Column(nullable = false, length = 150)
	private String titulo;

	@Column(length = 2000)
	private String objetivo;

	@Column(length = 2000)
	private String metodologia;

	@Column(name = "recursos_tecnologicos", length = 2000)
	private String recursosTecnologicos;

	@Column(name = "materiais_didaticos", length = 2000)
	private String materiaisDidaticos;

	@Column(length = 2000)
	private String referencias;

	@Column(name = "data_execucao", nullable = false)
	private LocalDate dataExecucao;

	@Column(name = "duracao_horas_aula")
	private Integer duracaoHorasAula;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusPlanoDeAula status = StatusPlanoDeAula.RASCUNHO;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "turma_id", nullable = false)
	private Turma turma;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "disciplina_id", nullable = false)
	private Disciplina disciplina;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "bimestre_id")
	private Bimestre bimestre;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "plano_de_aula_objeto_conhecimento",
			joinColumns = @JoinColumn(name = "plano_de_aula_id"),
			inverseJoinColumns = @JoinColumn(name = "objeto_conhecimento_id"))
	private Set<ObjetoConhecimento> objetosConhecimento = new HashSet<>();

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "plano_de_aula_habilidade",
			joinColumns = @JoinColumn(name = "plano_de_aula_id"),
			inverseJoinColumns = @JoinColumn(name = "habilidade_id"))
	private Set<Habilidade> habilidades = new HashSet<>();

	@OneToMany(mappedBy = "planoDeAula", fetch = FetchType.LAZY)
	@OrderBy("criadoEm ASC")
	private List<MaterialApoio> materiais = new ArrayList<>();

	@OneToMany(mappedBy = "planoDeAula", fetch = FetchType.LAZY)
	@OrderBy("criadoEm ASC")
	private List<Atividade> atividades = new ArrayList<>();

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getObjetivo() {
		return objetivo;
	}

	public void setObjetivo(String objetivo) {
		this.objetivo = objetivo;
	}

	public String getMetodologia() {
		return metodologia;
	}

	public void setMetodologia(String metodologia) {
		this.metodologia = metodologia;
	}

	public String getRecursosTecnologicos() {
		return recursosTecnologicos;
	}

	public void setRecursosTecnologicos(String recursosTecnologicos) {
		this.recursosTecnologicos = recursosTecnologicos;
	}

	public String getMateriaisDidaticos() {
		return materiaisDidaticos;
	}

	public void setMateriaisDidaticos(String materiaisDidaticos) {
		this.materiaisDidaticos = materiaisDidaticos;
	}

	public String getReferencias() {
		return referencias;
	}

	public void setReferencias(String referencias) {
		this.referencias = referencias;
	}

	public LocalDate getDataExecucao() {
		return dataExecucao;
	}

	public void setDataExecucao(LocalDate dataExecucao) {
		this.dataExecucao = dataExecucao;
	}

	public Integer getDuracaoHorasAula() {
		return duracaoHorasAula;
	}

	public void setDuracaoHorasAula(Integer duracaoHorasAula) {
		this.duracaoHorasAula = duracaoHorasAula;
	}

	public StatusPlanoDeAula getStatus() {
		return status;
	}

	public void setStatus(StatusPlanoDeAula status) {
		this.status = status;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public Turma getTurma() {
		return turma;
	}

	public void setTurma(Turma turma) {
		this.turma = turma;
	}

	public Disciplina getDisciplina() {
		return disciplina;
	}

	public void setDisciplina(Disciplina disciplina) {
		this.disciplina = disciplina;
	}

	public Bimestre getBimestre() {
		return bimestre;
	}

	public void setBimestre(Bimestre bimestre) {
		this.bimestre = bimestre;
	}

	public Set<ObjetoConhecimento> getObjetosConhecimento() {
		return objetosConhecimento;
	}

	public Set<Habilidade> getHabilidades() {
		return habilidades;
	}

	public List<MaterialApoio> getMateriais() {
		return materiais;
	}

	public List<Atividade> getAtividades() {
		return atividades;
	}

}
