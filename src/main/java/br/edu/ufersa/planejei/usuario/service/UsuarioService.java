package br.edu.ufersa.planejei.usuario.service;

import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.NaoAutenticadoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import br.edu.ufersa.planejei.usuario.service.command.DadosCadastroCommand;
import br.edu.ufersa.planejei.usuario.service.command.DadosPerfilCommand;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/**
 * Regras de usuário.
 *
 * <p>O e-mail é normalizado para minúsculas antes de gravar e de buscar. Isso
 * resolve a diferença de caixa sem depender de extensão {@code citext} no
 * banco. A senha em texto puro só existe no cadastro e na troca de senha; o
 * banco guarda apenas o hash BCrypt.</p>
 */
@Service
public class UsuarioService {

	private static final int SENHA_MINIMA = 8;
	private static final int SENHA_MAXIMA = 72;

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Cadastro público: recebe a senha em texto puro e aplica BCrypt.
	 */
	@Transactional
	public Usuario cadastrar(DadosCadastroCommand comando) {
		exigirTexto(comando.nome(), "nome");
		exigirTexto(comando.email(), "email");
		exigirTexto(comando.senha(), "senha");
		validarTamanhoSenha(comando.senha());

		String hash = passwordEncoder.encode(comando.senha());
		return criarComHash(new NovoUsuarioCommand(
				comando.nome(), comando.email(), hash, null));
	}

	/**
	 * Criação interna com hash já calculado.
	 *
	 * <p>Usada por seeds e testes. O cadastro público passa por
	 * {@link #cadastrar(DadosCadastroCommand)}.</p>
	 */
	@Transactional
	public Usuario criarComHash(NovoUsuarioCommand comando) {
		exigirTexto(comando.nome(), "nome");
		exigirTexto(comando.email(), "email");
		exigirTexto(comando.senhaHash(), "senhaHash");

		String email = normalizarEmail(comando.email());
		if (usuarioRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflitoException("E-mail já cadastrado");
		}

		Usuario usuario = new Usuario();
		usuario.setNome(comando.nome().trim());
		usuario.setEmail(email);
		usuario.setSenhaHash(comando.senhaHash());
		usuario.setFotoUrl(comando.fotoUrl());
		return usuarioRepository.save(usuario);
	}

	@Transactional(readOnly = true)
	public Usuario autenticar(String email, String senha) {
		exigirTexto(email, "email");
		exigirTexto(senha, "senha");

		Usuario usuario = usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email))
				.orElseThrow(() -> new NaoAutenticadoException("E-mail ou senha inválidos"));

		if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
			throw new NaoAutenticadoException("E-mail ou senha inválidos");
		}
		return usuario;
	}

	@Transactional(readOnly = true)
	public Usuario buscarPorId(UUID id) {
		return usuarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
	}

	@Transactional(readOnly = true)
	public Usuario buscarPorEmail(String email) {
		exigirTexto(email, "email");
		return usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email))
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
	}

	@Transactional
	public Usuario atualizarPerfil(UUID id, DadosPerfilCommand comando) {
		exigirTexto(comando.nome(), "nome");
		Usuario usuario = buscarPorId(id);
		usuario.setNome(comando.nome().trim());
		usuario.setFotoUrl(comando.fotoUrl());
		return usuario;
	}

	@Transactional
	public void alterarSenha(UUID id, String senhaAtual, String novaSenha) {
		exigirTexto(senhaAtual, "senhaAtual");
		exigirTexto(novaSenha, "novaSenha");
		validarTamanhoSenha(novaSenha);

		Usuario usuario = buscarPorId(id);
		if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
			throw new RegraDeNegocioException("Senha atual incorreta");
		}
		if (passwordEncoder.matches(novaSenha, usuario.getSenhaHash())) {
			throw new RegraDeNegocioException(
					"A nova senha deve ser diferente da senha atual");
		}
		usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
	}

	/**
	 * Redefinição de senha com token temporário (RF003). Não exige a senha
	 * atual: a posse do token é a prova de identidade. A troca autenticada
	 * continua em {@link #alterarSenha}.
	 */
	@Transactional
	public void redefinirSenha(UUID id, String novaSenha) {
		exigirTexto(novaSenha, "novaSenha");
		validarTamanhoSenha(novaSenha);
		Usuario usuario = buscarPorId(id);
		usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
	}

	public static String normalizarEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static void validarTamanhoSenha(String senha) {
		if (senha.length() < SENHA_MINIMA || senha.length() > SENHA_MAXIMA) {
			throw new RegraDeNegocioException(
					"A senha deve ter entre " + SENHA_MINIMA + " e "
							+ SENHA_MAXIMA + " caracteres");
		}
		if (senha.getBytes(StandardCharsets.UTF_8).length > SENHA_MAXIMA) {
			throw new RegraDeNegocioException(
					"A senha deve ter entre " + SENHA_MINIMA + " e "
							+ SENHA_MAXIMA + " caracteres e no máximo "
							+ SENHA_MAXIMA + " bytes");
		}
	}

	private static void exigirTexto(String valor, String campo) {
		if (valor == null || valor.isBlank()) {
			throw new RegraDeNegocioException("O campo '" + campo + "' é obrigatório");
		}
	}

}
