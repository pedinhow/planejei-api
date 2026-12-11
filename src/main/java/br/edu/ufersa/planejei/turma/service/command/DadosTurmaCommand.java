package br.edu.ufersa.planejei.turma.service.command;

import java.util.Set;
import java.util.UUID;

/**
 * Dados de uma turma. {@code anoSerie} é texto livre; {@code etapa} e
 * {@code ano} são opcionais e, quando ausentes, são derivados de
 * {@code anoSerie} pelo serviço (V19). {@code disciplinaIds} é opcional na
 * atualização: {@code null} preserva as associações atuais, conjunto vazio
 * remove todas e conjunto preenchido substitui as existentes. Na criação,
 * ausência significa turma sem disciplinas associadas.
 */
public record DadosTurmaCommand(
		String nome,
		String anoSerie,
		String etapa,
		Integer ano,
		UUID escolaId,
		Set<UUID> disciplinaIds) {

	/** Compatibilidade com chamadas internas e testes anteriores à V17. */
	public DadosTurmaCommand(String nome, String anoSerie, UUID escolaId) {
		this(nome, anoSerie, null, null, escolaId, Set.of());
	}

	/** Compatibilidade com a associação N:N introduzida na V17. */
	public DadosTurmaCommand(String nome, String anoSerie, UUID escolaId,
			Set<UUID> disciplinaIds) {
		this(nome, anoSerie, null, null, escolaId, disciplinaIds);
	}

	/** Conveniência para chamadas que informam etapa/ano sem disciplinas. */
	public DadosTurmaCommand(String nome, String anoSerie, String etapa, Integer ano,
			UUID escolaId) {
		this(nome, anoSerie, etapa, ano, escolaId, Set.of());
	}

}
