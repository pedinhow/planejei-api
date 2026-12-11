package br.edu.ufersa.planejei.usuario.controller;

import br.edu.ufersa.planejei.auditoria.dto.SessaoResumo;
import br.edu.ufersa.planejei.auditoria.service.SessaoAuditoriaService;
import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.common.web.dto.PaginaResponse;
import br.edu.ufersa.planejei.usuario.dto.AlterarEmailRequest;
import br.edu.ufersa.planejei.usuario.dto.EmailPendenteResponse;
import br.edu.ufersa.planejei.usuario.dto.MensagemResponse;
import br.edu.ufersa.planejei.usuario.dto.PerfilRequest;
import br.edu.ufersa.planejei.usuario.dto.SenhaRequest;
import br.edu.ufersa.planejei.usuario.dto.UsuarioMapper;
import br.edu.ufersa.planejei.usuario.dto.UsuarioResponse;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.AlteracaoEmailService;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.DadosPerfilCommand;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Perfil do professor autenticado (RF004).
 */
@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

	private final UsuarioService usuarioService;
	private final AlteracaoEmailService alteracaoEmailService;
	private final SessaoAuditoriaService sessaoAuditoriaService;

	public UsuarioController(UsuarioService usuarioService,
			AlteracaoEmailService alteracaoEmailService,
			SessaoAuditoriaService sessaoAuditoriaService) {
		this.usuarioService = usuarioService;
		this.alteracaoEmailService = alteracaoEmailService;
		this.sessaoAuditoriaService = sessaoAuditoriaService;
	}

	@GetMapping("/me")
	public UsuarioResponse buscarPerfil(@UsuarioAtual UUID usuarioId) {
		return UsuarioMapper.toResponse(usuarioService.buscarPorId(usuarioId));
	}

	@PutMapping("/me")
	public UsuarioResponse atualizarPerfil(@UsuarioAtual UUID usuarioId,
			@Valid @RequestBody PerfilRequest request) {
		Usuario usuario = usuarioService.atualizarPerfil(usuarioId,
				new DadosPerfilCommand(request.nome(), request.fotoUrl()));
		return UsuarioMapper.toResponse(usuario);
	}

	@PutMapping("/me/senha")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void alterarSenha(@UsuarioAtual UUID usuarioId,
			@Valid @RequestBody SenhaRequest request) {
		usuarioService.alterarSenha(usuarioId,
				request.senhaAtual(), request.novaSenha());
	}

	@PostMapping("/me/email")
	public MensagemResponse solicitarAlteracaoEmail(
			@UsuarioAtual UUID usuarioId,
			@Valid @RequestBody AlterarEmailRequest request) {
		alteracaoEmailService.solicitar(usuarioId, request.novoEmail());
		return new MensagemResponse(AlteracaoEmailService.MENSAGEM_SOLICITACAO);
	}

	@GetMapping("/me/email/pendente")
	public EmailPendenteResponse buscarEmailPendente(@UsuarioAtual UUID usuarioId) {
		return new EmailPendenteResponse(alteracaoEmailService.emailPendente(usuarioId));
	}

	/**
	 * Histórico das sessões do professor autenticado (RNF14). O dono vem de
	 * {@link UsuarioAtual}: nenhum parâmetro de consulta pode selecionar outro
	 * usuário. A duração é derivada dos eventos já registrados.
	 */
	@GetMapping("/me/sessoes")
	public PaginaResponse<SessaoResumo> listarSessoes(
			@PageableDefault(size = 10) Pageable pageable,
			@UsuarioAtual UUID usuarioId) {
		return PaginaResponse.de(
				sessaoAuditoriaService.listarSessoes(usuarioId, pageable));
	}

}
