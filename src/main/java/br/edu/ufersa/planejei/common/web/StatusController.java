package br.edu.ufersa.planejei.common.web;

import br.edu.ufersa.planejei.common.web.dto.StatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Endpoint de verificação da stack.
 *
 * <p>Confirma que HTTP, JSON, configuração externalizada e documentação OpenAPI
 * estão funcionando. É mantido como diagnóstico leve, separado dos recursos de
 * domínio.</p>
 */
@RestController
@RequestMapping("/api/v1/status")
public class StatusController {

	private final String aplicacao;
	private final String versao;

	public StatusController(
			@Value("${spring.application.name}") String aplicacao,
			@Value("${info.app.version}") String versao) {
		this.aplicacao = aplicacao;
		this.versao = versao;
	}

	@GetMapping
	public StatusResponse status() {
		return new StatusResponse(aplicacao, versao, Instant.now());
	}

}
