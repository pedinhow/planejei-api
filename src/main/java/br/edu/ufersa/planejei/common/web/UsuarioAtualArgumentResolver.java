package br.edu.ufersa.planejei.common.web;

import br.edu.ufersa.planejei.common.exception.NaoAutenticadoException;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.UUID;

/**
 * Resolve {@link UsuarioAtual} a partir do JWT autenticado.
 *
 * <p>O filtro do Spring Security valida o token e coloca o {@link Jwt} no
 * contexto; aqui só extraímos o UUID do {@code sub}. O header provisório
 * {@code X-Usuario-Id} foi removido na Etapa 8.</p>
 */
public class UsuarioAtualArgumentResolver implements HandlerMethodArgumentResolver {

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return parameter.hasParameterAnnotation(UsuarioAtual.class)
				&& UUID.class.equals(parameter.getParameterType());
	}

	@Override
	public Object resolveArgument(MethodParameter parameter,
			ModelAndViewContainer mavContainer,
			NativeWebRequest webRequest,
			WebDataBinderFactory binderFactory) {
		Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
		if (autenticacao == null || !autenticacao.isAuthenticated()
				|| !(autenticacao.getPrincipal() instanceof Jwt jwt)) {
			throw new NaoAutenticadoException("Autenticação necessária");
		}
		try {
			return UUID.fromString(jwt.getSubject());
		}
		catch (IllegalArgumentException ex) {
			throw new NaoAutenticadoException("Token sem identificador de usuário válido");
		}
	}

}
