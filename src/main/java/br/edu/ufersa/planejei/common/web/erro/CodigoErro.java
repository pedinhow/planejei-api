package br.edu.ufersa.planejei.common.web.erro;

import org.springframework.http.HttpStatus;

/**
 * Catálogo de erros da API.
 *
 * <p>O nome da constante é o código estável enviado ao cliente na propriedade
 * {@code codigo}. Ele não muda quando a mensagem muda, permitindo que
 * consumidores tratem o erro sem depender do texto. O {@code type} do
 * {@code ProblemDetail} (RFC 9457) é sempre {@code about:blank}.</p>
 */
public enum CodigoErro {

	VALIDACAO(HttpStatus.BAD_REQUEST, "Dados inválidos"),
	REGRA_DE_NEGOCIO(HttpStatus.BAD_REQUEST, "Regra de negócio violada"),
	CONFLITO(HttpStatus.CONFLICT, "Conflito com o estado atual"),
	CONFIRMACAO_EXCLUSAO_OBRIGATORIA(HttpStatus.CONFLICT,
			"Confirmação explícita obrigatória para excluir registros associados"),
	RECURSO_NAO_ENCONTRADO(HttpStatus.NOT_FOUND, "Recurso não encontrado"),
	ACESSO_NEGADO(HttpStatus.FORBIDDEN, "Acesso negado"),
	NAO_AUTENTICADO(HttpStatus.UNAUTHORIZED, "Não autenticado"),
	PARAMETRO_INVALIDO(HttpStatus.BAD_REQUEST, "Parâmetro inválido"),
	TOKEN_INVALIDO(HttpStatus.BAD_REQUEST, "Token inválido, expirado ou já utilizado"),
	FALHA_ENVIO_EMAIL(HttpStatus.SERVICE_UNAVAILABLE, "Falha no envio de e-mail"),
	CORPO_INVALIDO(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido"),
	METODO_NAO_SUPORTADO(HttpStatus.METHOD_NOT_ALLOWED, "Método não suportado"),
	TIPO_MIDIA_NAO_SUPORTADO(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
			"Tipo de mídia não suportado"),
	NAO_ACEITAVEL(HttpStatus.NOT_ACCEPTABLE, "Formato não aceitável"),
	ARQUIVO_MUITO_GRANDE(HttpStatus.PAYLOAD_TOO_LARGE,
			"Arquivo muito grande"),
	ERRO_INTERNO(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno");

	private final HttpStatus status;
	private final String titulo;

	CodigoErro(HttpStatus status, String titulo) {
		this.status = status;
		this.titulo = titulo;
	}

	public HttpStatus status() {
		return status;
	}

	public String titulo() {
		return titulo;
	}

}
