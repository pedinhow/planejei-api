package br.edu.ufersa.planejei.usuario.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.config.EmailProperties;
import br.edu.ufersa.planejei.notificacao.EnvioEmail;
import br.edu.ufersa.planejei.usuario.entity.TipoTokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.TokenAcesso;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Alteração de e-mail com confirmação (RF004).
 *
 * <p>O endereço antigo continua ativo até que o professor acesse o link
 * enviado ao novo endereço. A disponibilidade é conferida na solicitação e
 * novamente na confirmação, para cobrir o intervalo entre os dois passos.</p>
 */
@Service
public class AlteracaoEmailService {

	public static final String MENSAGEM_SOLICITACAO =
			"Enviamos um link de confirmação para o novo e-mail. "
					+ "Seu e-mail atual continua ativo até a confirmação.";

	public static final String MENSAGEM_CONFIRMACAO =
			"E-mail alterado com sucesso.";

	private final UsuarioRepository usuarioRepository;
	private final TokenAcessoService tokenService;
	private final EnvioEmail envioEmail;
	private final EmailProperties emailProperties;
	private final LogAuditoriaService logAuditoriaService;

	public AlteracaoEmailService(UsuarioRepository usuarioRepository,
			TokenAcessoService tokenService,
			EnvioEmail envioEmail,
			EmailProperties emailProperties,
			LogAuditoriaService logAuditoriaService) {
		this.usuarioRepository = usuarioRepository;
		this.tokenService = tokenService;
		this.envioEmail = envioEmail;
		this.emailProperties = emailProperties;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional
	public void solicitar(UUID usuarioId, String novoEmail) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new br.edu.ufersa.planejei.common.exception
						.RecursoNaoEncontradoException("Usuário não encontrado"));
		String email = UsuarioService.normalizarEmail(novoEmail);

		if (email.equals(usuario.getEmail())) {
			throw new ConflitoException("O novo e-mail deve ser diferente do atual");
		}
		validarDisponibilidade(email, usuarioId);

		String token = tokenService.emitir(
				usuario, TipoTokenAcesso.CONFIRMACAO_EMAIL, email);
		String link = emailProperties.link("/confirmar-email", token);

		envioEmail.enviar(email,
				"Planejei — confirmação de novo e-mail",
				"Recebemos um pedido para usar este endereço na sua conta Planejei.\n\n"
						+ "Confirme acessando o link abaixo:\n"
						+ link + "\n\n"
						+ "Seu e-mail atual continua ativo até a confirmação. "
						+ "Se não foi você, ignore esta mensagem.");

		logAuditoriaService.registrar(usuarioId, "SOLICITAR_ALTERACAO_EMAIL",
				"Usuario", usuarioId, Map.of("novoEmail", email));
	}

	@Transactional
	public void confirmar(String token) {
		TokenAcesso registro = tokenService.validar(
				token, TipoTokenAcesso.CONFIRMACAO_EMAIL);
		String novoEmail = registro.getNovoEmail();
		if (novoEmail == null || novoEmail.isBlank()) {
			throw new br.edu.ufersa.planejei.common.exception
					.TokenInvalidoException("Token de confirmação inválido");
		}

		Usuario usuario = registro.getUsuario();
		validarDisponibilidade(novoEmail, usuario.getId());

		String emailAnterior = usuario.getEmail();
		usuario.setEmail(novoEmail);
		tokenService.consumir(registro);

		logAuditoriaService.registrar(usuario.getId(), "CONFIRMAR_EMAIL",
				"Usuario", usuario.getId(),
				Map.of("emailAnterior", emailAnterior, "emailNovo", novoEmail));
	}

	@Transactional(readOnly = true)
	public String emailPendente(UUID usuarioId) {
		return tokenService.emailPendente(usuarioId);
	}

	private void validarDisponibilidade(String email, UUID usuarioId) {
		Optional<Usuario> ocupante = usuarioRepository.findByEmailIgnoreCase(email);
		if (ocupante.isPresent() && !ocupante.get().getId().equals(usuarioId)) {
			throw new ConflitoException("E-mail já cadastrado");
		}
	}

}
