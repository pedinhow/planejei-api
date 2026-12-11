package br.edu.ufersa.planejei.auditoria.service;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.auditoria.repository.LogAuditoriaRepository;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

/**
 * Registro de auditoria.
 *
 * <p>Os detalhes são serializados como JSONB. O Boot 4 usa Jackson 3
 * ({@code tools.jackson}), por isso o bean injetado é {@link JsonMapper}.</p>
 *
 * <p>{@code usuarioId} pode ser nulo para ações anônimas, como tentativa de
 * login com e-mail inexistente. O IP vem de {@link IpCliente} e pode ser nulo
 * fora de uma requisição HTTP.</p>
 *
 * <p>O método usa a transação corrente ({@code REQUIRED}). Em operações de
 * leitura que também auditam, o serviço chamador deve ser transacional de
 * escrita; em login, a auditoria é chamada pelo controller depois que a
 * transação de autenticação terminou, para que a falha não desfaça o log.</p>
 */
@Service
public class LogAuditoriaService {

	private final LogAuditoriaRepository logAuditoriaRepository;
	private final UsuarioRepository usuarioRepository;
	private final IpCliente ipCliente;
	private final JsonMapper jsonMapper;

	public LogAuditoriaService(LogAuditoriaRepository logAuditoriaRepository,
			UsuarioRepository usuarioRepository,
			IpCliente ipCliente,
			JsonMapper jsonMapper) {
		this.logAuditoriaRepository = logAuditoriaRepository;
		this.usuarioRepository = usuarioRepository;
		this.ipCliente = ipCliente;
		this.jsonMapper = jsonMapper;
	}

	@Transactional
	public LogAuditoria registrar(UUID usuarioId, String acao, String entidade,
			UUID entidadeId, Map<String, Object> detalhes) {
		LogAuditoria log = new LogAuditoria();
		log.setUsuario(usuarioId == null
				? null
				: usuarioRepository.getReferenceById(usuarioId));
		log.setAcao(acao);
		log.setEntidade(entidade);
		log.setEntidadeId(entidadeId);
		log.setDetalhes(jsonMapper.writeValueAsString(
				detalhes == null ? Map.of() : detalhes));
		log.setIp(ipCliente.obter());
		return logAuditoriaRepository.save(log);
	}

	/**
	 * Registra o encerramento declarado de uma sessão (RNF14).
	 *
	 * <p>O {@code sessionId} vai em {@code entidadeId} e em {@code detalhes},
	 * permitindo associar o {@code FIM_SESSAO} ao {@code LOGIN} que o originou.
	 * Um segundo logout da mesma sessão não grava outro evento: a sessão já
	 * estava encerrada.</p>
	 *
	 * <p>Não há horário de encerramento "inventado": {@code criado_em} é
	 * preenchido pelo mecanismo de auditoria existente. Sessões sem este
	 * registro permanecem identificáveis como sessões sem encerramento
	 * declarado.</p>
	 */
	@Transactional
	public void encerrarSessao(UUID usuarioId, UUID sessionId) {
		boolean jaEncerrada = logAuditoriaRepository.existsByAcaoAndEntidadeAndEntidadeId(
				"FIM_SESSAO", "Sessao", sessionId);
		if (jaEncerrada) {
			return;
		}
		registrar(usuarioId, "FIM_SESSAO", "Sessao", sessionId,
				Map.of("sessionId", sessionId.toString()));
	}

}
