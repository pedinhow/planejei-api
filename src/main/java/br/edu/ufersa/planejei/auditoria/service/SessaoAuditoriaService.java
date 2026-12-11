package br.edu.ufersa.planejei.auditoria.service;

import br.edu.ufersa.planejei.auditoria.dto.SessaoResumo;
import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Consulta das sessões registradas em {@code log_auditoria} (RNF14).
 *
 * <p>O histórico é derivado dos eventos já gravados: não há nova entidade nem
 * duplicação de dados. Cada {@code LOGIN} é pareado com o {@code FIM_SESSAO}
 * de mesmo {@code sessionId} <strong>e mesmo professor</strong>, usando os
 * timestamps gerados no registro. Sessões sem encerramento não recebem fim
 * fictício.</p>
 */
@Service
public class SessaoAuditoriaService {

	public static final String ENCERRADA = "ENCERRADA";
	public static final String SEM_ENCERRAMENTO =
			"SEM_ENCERRAMENTO_REGISTRADO";
	public static final String INCONSISTENTE = "INCONSISTENTE";

	private final LogAuditoriaRepository logAuditoriaRepository;
	private final JsonMapper jsonMapper;

	public SessaoAuditoriaService(LogAuditoriaRepository logAuditoriaRepository,
			JsonMapper jsonMapper) {
		this.logAuditoriaRepository = logAuditoriaRepository;
		this.jsonMapper = jsonMapper;
	}

	@Transactional(readOnly = true)
	public Page<SessaoResumo> listarSessoes(UUID usuarioId, Pageable pageable) {
		Page<LogAuditoria> inicios =
				logAuditoriaRepository.findLoginsByUsuario(usuarioId, pageable);

		Map<UUID, LogAuditoria> fins = new HashMap<>();
		List<UUID> sessoesDaPagina = inicios.getContent().stream()
				.map(this::sessionId)
				.filter(Objects::nonNull)
				.toList();
		if (!sessoesDaPagina.isEmpty()) {
			logAuditoriaRepository.findFinsByUsuarioAndSessoes(
					usuarioId, sessoesDaPagina)
					.forEach(fim -> fins.putIfAbsent(fim.getEntidadeId(), fim));
		}

		List<SessaoResumo> resumos = inicios.getContent().stream()
				.map(inicio -> resumir(inicio, fins.get(sessionId(inicio))))
				.filter(Objects::nonNull)
				.toList();
		return new PageImpl<>(resumos, pageable, inicios.getTotalElements());
	}

	private SessaoResumo resumir(LogAuditoria inicio, LogAuditoria fim) {
		UUID sessao = sessionId(inicio);
		Instant inicioEm = inicio.getCriadoEm();
		// Registros antigos sem sessionId não podem ser pareados: não são
		// exibidos como sessão para não inventar identificador.
		if (sessao == null || inicioEm == null) {
			return null;
		}
		if (fim == null || fim.getCriadoEm() == null) {
			return new SessaoResumo(sessao, inicioEm, null, null, SEM_ENCERRAMENTO);
		}
		Instant fimEm = fim.getCriadoEm();
		if (fimEm.isBefore(inicioEm)) {
			return new SessaoResumo(sessao, inicioEm, fimEm, null, INCONSISTENTE);
		}
		long duracao = Duration.between(inicioEm, fimEm).getSeconds();
		return new SessaoResumo(sessao, inicioEm, fimEm, duracao, ENCERRADA);
	}

	private UUID sessionId(LogAuditoria log) {
		if (log.getDetalhes() == null || log.getDetalhes().isBlank()) {
			return null;
		}
		try {
			Object valor = jsonMapper.readValue(log.getDetalhes(), Map.class)
					.get("sessionId");
			return valor == null ? null : UUID.fromString(valor.toString());
		} catch (RuntimeException ex) {
			return null;
		}
	}

}
