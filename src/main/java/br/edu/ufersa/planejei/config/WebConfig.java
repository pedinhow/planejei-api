package br.edu.ufersa.planejei.config;

import br.edu.ufersa.planejei.common.web.UsuarioAtualArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Configuração MVC.
 *
 * <p>Registra o resolvedor de {@code @UsuarioAtual}. O resolvedor é criado
 * aqui, e não como bean, para não depender de varredura de componentes nos
 * testes de fatia web.</p>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(new UsuarioAtualArgumentResolver());
	}

}
