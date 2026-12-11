package br.edu.ufersa.planejei.usuario.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida a senha em caracteres e em bytes.
 *
 * <p>O BCrypt aceita no máximo 72 <strong>bytes</strong>. Um limite só de
 * caracteres deixaria passar senhas com acentos ou emoji que estouram esse
 * tamanho em UTF-8 e fariam o encoder lançar exceção.</p>
 */
@Documented
@Constraint(validatedBy = SenhaValidaValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER,
		ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface SenhaValida {

	String message() default "A senha deve ter entre 8 e 72 caracteres e no máximo 72 bytes";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
