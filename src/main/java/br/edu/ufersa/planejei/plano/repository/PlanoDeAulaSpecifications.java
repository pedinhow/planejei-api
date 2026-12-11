package br.edu.ufersa.planejei.plano.repository;

import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

/**
 * Filtros combináveis para a busca de planos de aula.
 *
 * <p>Cada método devolve uma {@link Specification} independente. O serviço
 * monta a consulta apenas com os filtros informados, sem precisar de um JPQL
 * gigante com parâmetros nulos. Os filtros opcionais devolvem
 * {@link Specification#unrestricted()} quando o valor é nulo; a exceção é
 * {@link #doUsuario(UUID)}, que é obrigatório — um dono nulo não pode virar
 * "todos os planos".</p>
 */
public final class PlanoDeAulaSpecifications {

	private PlanoDeAulaSpecifications() {
	}

	public static Specification<PlanoDeAula> doUsuario(UUID usuarioId) {
		if (usuarioId == null) {
			throw new IllegalArgumentException("usuarioId é obrigatório no filtro de dono");
		}
		return (root, query, cb) -> cb.equal(root.get("usuario").get("id"), usuarioId);
	}

	public static Specification<PlanoDeAula> comDataExecucaoEntre(LocalDate inicio, LocalDate fim) {
		if (inicio == null && fim == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> {
			if (inicio != null && fim != null) {
				return cb.between(root.get("dataExecucao"), inicio, fim);
			}
			if (inicio != null) {
				return cb.greaterThanOrEqualTo(root.get("dataExecucao"), inicio);
			}
			return cb.lessThanOrEqualTo(root.get("dataExecucao"), fim);
		};
	}

	public static Specification<PlanoDeAula> daTurma(UUID turmaId) {
		if (turmaId == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.equal(root.get("turma").get("id"), turmaId);
	}

	public static Specification<PlanoDeAula> daEscola(UUID escolaId) {
		if (escolaId == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) ->
				cb.equal(root.join("turma").join("escola").get("id"), escolaId);
	}

	public static Specification<PlanoDeAula> doBimestre(UUID bimestreId) {
		if (bimestreId == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.equal(root.get("bimestre").get("id"), bimestreId);
	}

	public static Specification<PlanoDeAula> comStatus(StatusPlanoDeAula status) {
		if (status == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.equal(root.get("status"), status);
	}

	/** Listagem padrão: planos ativos; arquivados exigem filtro explícito. */
	public static Specification<PlanoDeAula> ativos() {
		return (root, query, cb) ->
				cb.notEqual(root.get("status"), StatusPlanoDeAula.ARQUIVADO);
	}

	/**
	 * Busca textual por título, turma, escola e disciplina.
	 *
	 * <p>O termo é aplicado no banco, junto dos demais filtros e antes da
	 * paginação: a contagem total e as páginas refletem o mesmo conjunto.</p>
	 */
	public static Specification<PlanoDeAula> comBusca(String busca) {
		if (busca == null || busca.isBlank()) {
			return Specification.unrestricted();
		}
		String padrao = "%" + busca.trim().toLowerCase(Locale.ROOT) + "%";
		return (root, query, cb) -> {
			var turma = root.join("turma");
			return cb.or(
					cb.like(cb.lower(root.get("titulo")), padrao),
					cb.like(cb.lower(turma.get("nome")), padrao),
					cb.like(cb.lower(turma.join("escola").get("nome")), padrao),
					cb.like(cb.lower(root.get("disciplina").get("nome")), padrao));
		};
	}

}
