package br.edu.ufersa.planejei.usuario.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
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

/**
 * Recuperação de senha (RF003).
 *
 * <p>A resposta da solicitação é sempre a mesma, exista ou não o e-mail. O
 * token é de uso único, temporário e exclusive desta finalidade; o valor em
 * texto puro nunca é devolvido pela API nem registrado em log/auditoria.</p>
 */
@Service
public class RecuperacaoSenhaService {

	public static final String MENSAGEM_GENERICA =
			"Se o e-mail estiver cadastrado, você receberá as instruções para redefinir sua senha.";

	private final UsuarioRepository usuarioRepository;
	private final UsuarioService usuarioService;
	private final TokenAcessoService tokenService;
	private final EnvioEmail envioEmail;
	private final EmailProperties emailProperties;
	private final LogAuditoriaService logAuditoriaService;

	public RecuperacaoSenhaService(UsuarioRepository usuarioRepository,
			UsuarioService usuarioService,
			TokenAcessoService tokenService,
			EnvioEmail envioEmail,
			EmailProperties emailProperties,
			LogAuditoriaService logAuditoriaService) {
		this.usuarioRepository = usuarioRepository;
		this.usuarioService = usuarioService;
		this.tokenService = tokenService;
		this.envioEmail = envioEmail;
		this.emailProperties = emailProperties;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional
	public void solicitar(String email) {
		Optional<Usuario> encontrado = usuarioRepository.findByEmailIgnoreCase(
				UsuarioService.normalizarEmail(email));
		if (encontrado.isEmpty()) {
			return;
		}

		Usuario usuario = encontrado.get();
		String token = tokenService.emitir(
				usuario, TipoTokenAcesso.RECUPERACAO_SENHA, null);
		String link = emailProperties.link("/redefinir-senha", token);

		envioEmail.enviar(usuario.getEmail(),
				"Planejei — redefinição de senha",
				"Recebemos um pedido para redefinir sua senha.\n\n"
						+ "Acesse o link abaixo para escolher uma nova senha:\n"
						+ link + "\n\n"
						+ "O link expira em breve e pode ser usado uma única vez. "
						+ "Se não foi você, ignore esta mensagem.");

		logAuditoriaService.registrar(usuario.getId(), "SOLICITAR_RECUPERACAO",
				"Usuario", usuario.getId(), Map.of("email", usuario.getEmail()));
	}

	@Transactional
	public void redefinir(String token, String novaSenha) {
		TokenAcesso registro = tokenService.validar(
				token, TipoTokenAcesso.RECUPERACAO_SENHA);
		Usuario usuario = registro.getUsuario();

		usuarioService.redefinirSenha(usuario.getId(), novaSenha);
		tokenService.consumir(registro);

		logAuditoriaService.registrar(usuario.getId(), "REDEFINIR_SENHA",
				"Usuario", usuario.getId(), Map.of());
	}

}
