package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.common.exception.NaoAutenticadoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.service.UsuarioService;
import br.edu.ufersa.planejei.usuario.service.command.DadosCadastroCommand;
import br.edu.ufersa.planejei.usuario.service.command.DadosPerfilCommand;
import br.edu.ufersa.planejei.usuario.service.command.NovoUsuarioCommand;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regras de usuário: normalização de e-mail, duplicidade e perfil.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UsuarioServiceTest {

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void criarNormalizaEmailParaMinusculas() {
		Usuario usuario = usuarioService.criarComHash(new NovoUsuarioCommand(
				"  Maria  ", "  Maria.Silva@Planejei.Local  ", "hash", null));

		assertThat(usuario.getNome()).isEqualTo("Maria");
		assertThat(usuario.getEmail()).isEqualTo("maria.silva@planejei.local");
	}

	@Test
	void criarRecusaEmailDuplicadoIgnorandoCaixa() {
		usuarioService.criarComHash(new NovoUsuarioCommand(
				"Maria", "maria@planejei.local", "hash", null));

		assertThatThrownBy(() -> usuarioService.criarComHash(new NovoUsuarioCommand(
				"Outra Maria", "MARIA@planejei.local", "hash", null)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("E-mail já cadastrado");
	}

	@Test
	void criarRecusaCamposObrigatorios() {
		assertThatThrownBy(() -> usuarioService.criarComHash(new NovoUsuarioCommand(
				" ", "x@planejei.local", "hash", null)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("nome");

		assertThatThrownBy(() -> usuarioService.criarComHash(new NovoUsuarioCommand(
				"X", null, "hash", null)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("email");

		assertThatThrownBy(() -> usuarioService.criarComHash(new NovoUsuarioCommand(
				"X", "x@planejei.local", " ", null)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("senhaHash");
	}

	@Test
	void atualizarPerfilAlteraNomeEFoto() {
		Usuario usuario = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Antigo", "perfil-" + UUID.randomUUID() + "@planejei.local", "hash", null));

		Usuario atualizado = usuarioService.atualizarPerfil(usuario.getId(),
				new DadosPerfilCommand("Novo", "https://exemplo/foto.png"));

		assertThat(atualizado.getNome()).isEqualTo("Novo");
		assertThat(atualizado.getFotoUrl()).isEqualTo("https://exemplo/foto.png");
	}

	@Test
	void buscarPorEmailNormalizaCaixa() {
		Usuario usuario = usuarioService.criarComHash(new NovoUsuarioCommand(
				"Maria", "busca-" + UUID.randomUUID() + "@planejei.local", "hash", null));

		Usuario encontrado = usuarioService.buscarPorEmail(
				usuario.getEmail().toUpperCase());

		assertThat(encontrado.getId()).isEqualTo(usuario.getId());
	}

	@Test
	void buscarInexistenteLancaRecursoNaoEncontrado() {
		assertThatThrownBy(() -> usuarioService.buscarPorId(UUID.randomUUID()))
				.isInstanceOf(RecursoNaoEncontradoException.class);

		assertThatThrownBy(() -> usuarioService.buscarPorEmail("ninguem@planejei.local"))
				.isInstanceOf(RecursoNaoEncontradoException.class);
	}

	@Test
	void cadastrarGeraHashBcrypt() {
		String senha = "senha-segura-123";
		Usuario usuario = usuarioService.cadastrar(new DadosCadastroCommand(
				"Maria", "cadastro-" + UUID.randomUUID() + "@planejei.local", senha));

		assertThat(usuario.getSenhaHash()).isNotEqualTo(senha);
		assertThat(passwordEncoder.matches(senha, usuario.getSenhaHash())).isTrue();
	}

	@Test
	void cadastrarRecusaSenhaForaDoLimite() {
		assertThatThrownBy(() -> usuarioService.cadastrar(new DadosCadastroCommand(
				"Maria", "curta-" + UUID.randomUUID() + "@planejei.local", "123")))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("8 e 72");

		assertThatThrownBy(() -> usuarioService.cadastrar(new DadosCadastroCommand(
				"Maria", "longa-" + UUID.randomUUID() + "@planejei.local", "a".repeat(73))))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("8 e 72");
	}

	@Test
	void cadastrarRecusaSenhaAcimaDe72Bytes() {
		String senha = new String(Character.toChars(0x1F600)).repeat(30);

		assertThatThrownBy(() -> usuarioService.cadastrar(new DadosCadastroCommand(
				"Maria", "bytes-" + UUID.randomUUID() + "@planejei.local", senha)))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("72 bytes");
	}

	@Test
	void autenticarAceitaSenhaCorreta() {
		String email = "autenticar-" + UUID.randomUUID() + "@planejei.local";
		Usuario criado = usuarioService.cadastrar(
				new DadosCadastroCommand("Maria", email, "senha-segura-123"));

		Usuario autenticado = usuarioService.autenticar(email.toUpperCase(), "senha-segura-123");

		assertThat(autenticado.getId()).isEqualTo(criado.getId());
	}

	@Test
	void autenticarRecusaSenhaErradaComMensagemGenerica() {
		String email = "senha-errada-" + UUID.randomUUID() + "@planejei.local";
		usuarioService.cadastrar(new DadosCadastroCommand("Maria", email, "senha-segura-123"));

		assertThatThrownBy(() -> usuarioService.autenticar(email, "outra-senha"))
				.isInstanceOf(NaoAutenticadoException.class)
				.hasMessage("E-mail ou senha inválidos");
	}

	@Test
	void autenticarRecusaEmailInexistenteComMesmaMensagem() {
		assertThatThrownBy(() -> usuarioService.autenticar(
				"ninguem@planejei.local", "qualquer-senha"))
				.isInstanceOf(NaoAutenticadoException.class)
				.hasMessage("E-mail ou senha inválidos");
	}

	@Test
	void alterarSenhaExigeSenhaAtualCorreta() {
		Usuario usuario = usuarioService.cadastrar(new DadosCadastroCommand(
				"Maria", "troca-" + UUID.randomUUID() + "@planejei.local", "senha-atual-123"));

		assertThatThrownBy(() -> usuarioService.alterarSenha(
				usuario.getId(), "senha-errada", "senha-nova-456"))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessage("Senha atual incorreta");

		usuarioService.alterarSenha(usuario.getId(), "senha-atual-123", "senha-nova-456");

		assertThat(passwordEncoder.matches("senha-nova-456", usuario.getSenhaHash())).isTrue();
		assertThat(passwordEncoder.matches("senha-atual-123", usuario.getSenhaHash())).isFalse();
	}

	@Test
	void alterarSenhaRecusaRepetirSenhaAtual() {
		Usuario usuario = usuarioService.cadastrar(new DadosCadastroCommand(
				"Maria", "repetida-" + UUID.randomUUID() + "@planejei.local", "senha-atual-123"));

		assertThatThrownBy(() -> usuarioService.alterarSenha(
				usuario.getId(), "senha-atual-123", "senha-atual-123"))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("diferente");
	}

}
