package br.edu.ufersa.planejei.usuario.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

/**
 * Implementação de {@link SenhaValida}.
 *
 * <p>Valores nulos ou em branco são aceitos aqui para que {@code @NotBlank}
 * produza a mensagem de obrigatoriedade. A validação real exige de 8 a 72
 * caracteres e no máximo 72 bytes em UTF-8.</p>
 */
public class SenhaValidaValidator implements ConstraintValidator<SenhaValida, String> {

	private static final int TAMANHO_MINIMO = 8;
	private static final int TAMANHO_MAXIMO = 72;

	@Override
	public boolean isValid(String senha, ConstraintValidatorContext context) {
		if (senha == null || senha.isBlank()) {
			return true;
		}
		if (senha.length() < TAMANHO_MINIMO || senha.length() > TAMANHO_MAXIMO) {
			return false;
		}
		return senha.getBytes(StandardCharsets.UTF_8).length <= TAMANHO_MAXIMO;
	}

}
