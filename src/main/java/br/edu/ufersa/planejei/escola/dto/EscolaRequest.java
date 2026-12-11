package br.edu.ufersa.planejei.escola.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados cadastrais de escola.
 *
 * <p>Os limites espelham as colunas do banco. A validação de obrigatoriedade
 * do nome também existe no serviço; aqui ela evita chegar à regra de negócio
 * com dados incompletos.</p>
 */
public record EscolaRequest(
		@NotBlank(message = "O campo 'nome' é obrigatório")
		@Size(max = 150, message = "O campo 'nome' deve ter no máximo 150 caracteres")
		String nome,

		@Size(max = 255, message = "O campo 'endereco' deve ter no máximo 255 caracteres")
		String endereco,

		@Size(max = 20, message = "O campo 'telefone' deve ter no máximo 20 caracteres")
		String telefone,

		@Email(message = "O campo 'emailContato' deve ser um e-mail válido")
		@Size(max = 255, message = "O campo 'emailContato' deve ter no máximo 255 caracteres")
		String emailContato) {
}
