package br.edu.ufersa.planejei.common.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injeta o id do professor autenticado no controller.
 *
 * <p>O valor é o UUID do professor, extraído do {@code sub} do JWT pelo
 * {@link UsuarioAtualArgumentResolver}. Os controllers não conhecem o
 * mecanismo de autenticação.</p>
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UsuarioAtual {
}
