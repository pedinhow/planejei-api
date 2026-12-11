package br.edu.ufersa.planejei.security;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/** Consulta e grava revogações de JWT sem persistir o token original. */
@Service
public class TokenRevogacaoService {

	private final TokenRevogadoRepository tokenRevogadoRepository;
	private final LogAuditoriaService logAuditoriaService;

	public TokenRevogacaoService(TokenRevogadoRepository tokenRevogadoRepository,
			LogAuditoriaService logAuditoriaService) {
		this.tokenRevogadoRepository = tokenRevogadoRepository;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional(readOnly = true)
	public boolean estaRevogado(String token) {
		if (token == null || token.isBlank()) {
			return false;
		}
		return tokenRevogadoRepository.existsByTokenHashAndExpiraEmAfter(
				hash(token), Instant.now());
	}

	/** Revoga o JWT atual e preserva o evento de fim de sessão na mesma transação. */
	@Transactional
	public void revogar(String token, Instant expiraEm, UUID usuarioId, UUID sessionId) {
		if (token == null || token.isBlank() || expiraEm == null) {
			throw new IllegalArgumentException("JWT autenticado e expiração são obrigatórios");
		}
		if (expiraEm.isAfter(Instant.now())) {
			tokenRevogadoRepository.salvarRevogacao(hash(token), expiraEm);
		}
		logAuditoriaService.encerrarSessao(usuarioId, sessionId);
	}

	/** Remove registros expirados; a validade original do JWT limita a retenção. */
	@Scheduled(initialDelay = 3_600_000L, fixedDelay = 3_600_000L)
	@Transactional
	public void limparExpirados() {
		tokenRevogadoRepository.deleteByExpiraEmLessThanEqual(Instant.now());
	}

	static String hash(String token) {
		try {
			byte[] resumo = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumo);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 não está disponível", ex);
		}
	}

}
