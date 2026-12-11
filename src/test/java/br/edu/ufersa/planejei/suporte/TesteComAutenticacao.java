package br.edu.ufersa.planejei.suporte;

import br.edu.ufersa.planejei.security.JwtService;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Base para testes de controller que precisam de um JWT válido.
 *
 * <p>Gera o token pelo mesmo {@link JwtService} da aplicação, validando o
 * caminho real de autenticação em vez de usar o antigo header provisório.</p>
 */
public abstract class TesteComAutenticacao {

	@Autowired
	private JwtService jwtService;

	protected String token(Usuario usuario) {
		return "Bearer " + jwtService.gerar(usuario).valor();
	}

}
