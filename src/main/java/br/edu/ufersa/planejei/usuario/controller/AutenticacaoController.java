package br.edu.ufersa.planejei.usuario.controller;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.common.exception.AcessoNegadoException;
import br.edu.ufersa.planejei.common.exception.NaoAutenticadoException;
import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.security.JwtService;
import br.edu.ufersa.planejei.security.TokenGerado;
import br.edu.ufersa.planejei.security.TokenRevogacaoService;
import br.edu.ufersa.planejei.usuario.dto.CadastroRequest;
import br.edu.ufersa.planejei.usuario.dto.ConfirmarEmailRequest;
import br.edu.ufersa.planejei.usuario.dto.LoginRequest;
import br.edu.ufersa.planejei.usuario.dto.LoginResponse;
import br.edu.ufersa.planejei.usuario.dto.LogoutRequest;
import br.edu.ufersa.planejei.usuario.dto.MensagemResponse;
import br.edu.ufersa.planejei.usuario.dto.RedefinirSenhaRequest;
import br.edu.ufersa.planejei.usuario.dto.RecuperacaoSenhaRequest;
import br.edu.ufersa.planejei.usuario.dto.UsuarioMapper;
import br.edu.ufersa.planejei.usuario.dto.UsuarioResponse;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.AlteracaoEmailService;
import br.edu.ufersa.planejei.usuario.service.RecuperacaoSenhaService;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.DadosCadastroCommand;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * Cadastro, login e fluxos públicos de recuperação e confirmação de e-mail.
 *
 * <p>Cadastro e login mantêm os contratos atuais. As rotas de recuperação e
 * confirmação respondem sempre com a mesma mensagem, sem revelar se o endereço
 * existe ou se há solicitação pendente.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AutenticacaoController {

	private final UsuarioService usuarioService;
	private final JwtService jwtService;
	private final TokenRevogacaoService tokenRevogacaoService;
	private final LogAuditoriaService logAuditoriaService;
	private final RecuperacaoSenhaService recuperacaoSenhaService;
	private final AlteracaoEmailService alteracaoEmailService;

	public AutenticacaoController(UsuarioService usuarioService,
			JwtService jwtService,
			TokenRevogacaoService tokenRevogacaoService,
			LogAuditoriaService logAuditoriaService,
			RecuperacaoSenhaService recuperacaoSenhaService,
			AlteracaoEmailService alteracaoEmailService) {
		this.usuarioService = usuarioService;
		this.jwtService = jwtService;
		this.tokenRevogacaoService = tokenRevogacaoService;
		this.logAuditoriaService = logAuditoriaService;
		this.recuperacaoSenhaService = recuperacaoSenhaService;
		this.alteracaoEmailService = alteracaoEmailService;
	}

	@PostMapping("/cadastro")
	public ResponseEntity<UsuarioResponse> cadastrar(
			@Valid @RequestBody CadastroRequest request) {
		Usuario usuario = usuarioService.cadastrar(new DadosCadastroCommand(
				request.nome(), request.email(), request.senha()));
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(UsuarioMapper.toResponse(usuario));
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		Usuario usuario;
		try {
			usuario = usuarioService.autenticar(request.email(), request.senha());
		} catch (NaoAutenticadoException ex) {
			logAuditoriaService.registrar(null, "LOGIN_FALHA", "Usuario", null,
					Map.of("email", UsuarioService.normalizarEmail(request.email())));
			throw ex;
		}

		// Cada login tem seu próprio identificador, mesmo para o mesmo
		// professor em abas ou dispositivos diferentes. Ele não é o prazo de
		// validade do JWT: esse continua sendo expiraEm.
		String sessionId = UUID.randomUUID().toString();
		logAuditoriaService.registrar(usuario.getId(), "LOGIN", "Usuario",
				usuario.getId(),
				Map.of("email", usuario.getEmail(), "sessionId", sessionId));

		TokenGerado token = jwtService.gerar(usuario, sessionId);
		return new LoginResponse(
				token.valor(),
				"Bearer",
				token.expiraEm(),
				UsuarioMapper.toResponse(usuario),
				sessionId);
	}

	/**
	 * Encerra a sessão declarada pelo professor.
	 *
	 * <p>O usuário vem de {@link UsuarioAtual} e o {@code sessionId} do corpo
	 * precisa conferir com a claim {@code sid} do JWT autenticado. Assim um
	 * professor não consegue encerrar a sessão de outro professor. O hash do
	 * JWT atual é registrado até a expiração original, e o evento de auditoria
	 * é preservado na mesma transação.</p>
	 */
	@PostMapping("/logout")
	public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request,
			@UsuarioAtual UUID usuarioId, @AuthenticationPrincipal Jwt jwt) {
		String sid = jwt.getClaimAsString("sid");
		if (sid == null || !sid.equals(request.sessionId().toString())) {
			throw new AcessoNegadoException(
					"A sessão informada não corresponde à autenticação atual");
		}
		tokenRevogacaoService.revogar(jwt.getTokenValue(), jwt.getExpiresAt(),
				usuarioId, request.sessionId());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/recuperar-senha")
	public MensagemResponse recuperarSenha(
			@Valid @RequestBody RecuperacaoSenhaRequest request) {
		recuperacaoSenhaService.solicitar(request.email());
		return new MensagemResponse(RecuperacaoSenhaService.MENSAGEM_GENERICA);
	}

	@PostMapping("/redefinir-senha")
	public MensagemResponse redefinirSenha(
			@Valid @RequestBody RedefinirSenhaRequest request) {
		recuperacaoSenhaService.redefinir(request.token(), request.novaSenha());
		return new MensagemResponse("Senha redefinida com sucesso.");
	}

	@PostMapping("/confirmar-email")
	public MensagemResponse confirmarEmail(
			@Valid @RequestBody ConfirmarEmailRequest request) {
		alteracaoEmailService.confirmar(request.token());
		return new MensagemResponse(AlteracaoEmailService.MENSAGEM_CONFIRMACAO);
	}

}
