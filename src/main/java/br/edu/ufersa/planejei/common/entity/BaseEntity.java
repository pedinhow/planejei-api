package br.edu.ufersa.planejei.common.entity;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.util.UUID;

/**
 * Base de todas as entidades persistidas.
 *
 * <p>{@code @MappedSuperclass} indica que os campos desta classe são herdados
 * pelas entidades, mas ela própria não vira tabela. O id é um UUID gerado pela
 * aplicação ({@link GenerationType#UUID}), o mesmo tipo usado nas migrações.</p>
 *
 * <p>{@code equals}/{@code hashCode} usam o id e o tipo concreto da entidade.
 * Isso é necessário para usar entidades em {@code Set} (relações N:N): duas
 * instâncias ainda não persistidas têm id nulo e, portanto, não são iguais.</p>
 */
@MappedSuperclass
public abstract class BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	public UUID getId() {
		return id;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		BaseEntity other = (BaseEntity) o;
		return id != null && id.equals(other.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}

}
