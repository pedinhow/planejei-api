package br.edu.ufersa.planejei.disciplina.entity;

import br.edu.ufersa.planejei.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Disciplina escolar.
 *
 * <p>É tabela, e não enum, para permitir novos componentes curriculares sem
 * migração de tipo. A V4 semeia "Português"; a V16 armazena os demais
 * componentes do Ensino Fundamental para expansão futura.</p>
 *
 * <p>{@code selecionavel} controla a exposição na interface. A V16 semeou o
 * campo como {@code false} para os componentes além de Português; a V19
 * ativou todos os nove componentes do Ensino Fundamental, cuja compatibilidade
 * passou a ser verificada por etapa, ano e disciplina no serviço de plano.</p>
 */
@Entity
@Table(name = "disciplina")
public class Disciplina extends AuditableEntity {

	@Column(nullable = false, unique = true, length = 100)
	private String nome;

	@Column(nullable = false)
	private boolean selecionavel = false;

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public boolean isSelecionavel() {
		return selecionavel;
	}

	public void setSelecionavel(boolean selecionavel) {
		this.selecionavel = selecionavel;
	}

}
