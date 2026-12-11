package br.edu.ufersa.planejei.common.web;

import br.edu.ufersa.planejei.common.exception.AcessoNegadoException;
import br.edu.ufersa.planejei.common.exception.ArquivoMuitoGrandeException;
import br.edu.ufersa.planejei.common.exception.ConfirmacaoExclusaoNecessariaException;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.FalhaEnvioEmailException;
import br.edu.ufersa.planejei.common.exception.TokenInvalidoException;
import br.edu.ufersa.planejei.common.exception.NaoAutenticadoException;
import br.edu.ufersa.planejei.common.exception.ParametroInvalidoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.common.web.erro.CampoErro;
import br.edu.ufersa.planejei.common.web.erro.CodigoErro;
import br.edu.ufersa.planejei.common.web.erro.ProblemaFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.UUID;

/**
 * Tratamento global de erros da API.
 *
 * <p>Todas as respostas de erro seguem o {@link ProblemDetail} (RFC 9457), com
 * as extensões {@code codigo}, {@code horario} e {@code campos}. Conflitos de
 * estado (409) são separados das demais regras de negócio (400). Erros
 * inesperados (500) incluem ainda {@code traceId}, que correlaciona a resposta
 * ao stack trace registrado no log.</p>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(ConflitoException.class)
	public ProblemDetail conflito(ConflitoException ex, HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.CONFLITO, ex.getMessage(), request);
	}

	@ExceptionHandler(ConfirmacaoExclusaoNecessariaException.class)
	public ProblemDetail confirmacaoExclusao(ConfirmacaoExclusaoNecessariaException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(
				CodigoErro.CONFIRMACAO_EXCLUSAO_OBRIGATORIA, ex.getMessage(), request);
	}

	@ExceptionHandler(RegraDeNegocioException.class)
	public ProblemDetail regraDeNegocio(RegraDeNegocioException ex, HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.REGRA_DE_NEGOCIO, ex.getMessage(), request);
	}

	@ExceptionHandler(RecursoNaoEncontradoException.class)
	public ProblemDetail naoEncontrado(RecursoNaoEncontradoException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.RECURSO_NAO_ENCONTRADO, ex.getMessage(), request);
	}

	@ExceptionHandler(AcessoNegadoException.class)
	public ProblemDetail acessoNegado(AcessoNegadoException ex, HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.ACESSO_NEGADO, ex.getMessage(), request);
	}

	@ExceptionHandler(NaoAutenticadoException.class)
	public ProblemDetail naoAutenticado(NaoAutenticadoException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.NAO_AUTENTICADO, ex.getMessage(), request);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail validacao(MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		List<CampoErro> campos = ex.getBindingResult().getFieldErrors().stream()
				.map(erro -> new CampoErro(erro.getField(), erro.getDefaultMessage()))
				.toList();
		return ProblemaFactory.criar(CodigoErro.VALIDACAO,
				"Um ou mais campos são inválidos", request, campos);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ProblemDetail violacaoDeConstraint(ConstraintViolationException ex,
			HttpServletRequest request) {
		List<CampoErro> campos = ex.getConstraintViolations().stream()
				.map(violacao -> new CampoErro(
						violacao.getPropertyPath().toString(), violacao.getMessage()))
				.toList();
		return ProblemaFactory.criar(CodigoErro.VALIDACAO,
				"Um ou mais campos são inválidos", request, campos);
	}

	@ExceptionHandler(TokenInvalidoException.class)
	public ProblemDetail tokenInvalido(TokenInvalidoException ex, HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.TOKEN_INVALIDO, ex.getMessage(), request);
	}

	@ExceptionHandler(FalhaEnvioEmailException.class)
	public ProblemDetail falhaEnvioEmail(FalhaEnvioEmailException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.FALHA_ENVIO_EMAIL, ex.getMessage(), request);
	}

	@ExceptionHandler(ParametroInvalidoException.class)
	public ProblemDetail parametroInvalidoDeDominio(ParametroInvalidoException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.PARAMETRO_INVALIDO, ex.getMessage(), request);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ProblemDetail parametroInvalido(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.PARAMETRO_INVALIDO,
				"Parâmetro inválido: " + ex.getName(), request);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ProblemDetail parametroAusente(MissingServletRequestParameterException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.PARAMETRO_INVALIDO,
				"Parâmetro obrigatório ausente: " + ex.getParameterName(), request);
	}

	@ExceptionHandler(PropertyReferenceException.class)
	public ProblemDetail ordenacaoInvalida(PropertyReferenceException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.PARAMETRO_INVALIDO,
				"Parâmetro inválido: sort (propriedade '" + ex.getPropertyName()
						+ "' não existe)", request);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ProblemDetail corpoInvalido(HttpMessageNotReadableException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.CORPO_INVALIDO,
				"Corpo da requisição inválido", request);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ProblemDetail metodoNaoSuportado(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.METODO_NAO_SUPORTADO,
				"Método HTTP não suportado para este recurso: " + ex.getMethod(), request);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ProblemDetail midiaNaoSuportada(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.TIPO_MIDIA_NAO_SUPORTADO,
				"Tipo de mídia não suportado: " + ex.getContentType(), request);
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ProblemDetail formatoNaoAceitavel(HttpMediaTypeNotAcceptableException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.NAO_ACEITAVEL,
				"Formato de resposta não suportado", request);
	}

	@ExceptionHandler(ArquivoMuitoGrandeException.class)
	public ProblemDetail arquivoMuitoGrande(ArquivoMuitoGrandeException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.ARQUIVO_MUITO_GRANDE, ex.getMessage(), request);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ProblemDetail uploadAcimaDoLimite(MaxUploadSizeExceededException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.ARQUIVO_MUITO_GRANDE,
				"O arquivo enviado excede o limite permitido", request);
	}

	@ExceptionHandler(MissingServletRequestPartException.class)
	public ProblemDetail parteAusente(MissingServletRequestPartException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.PARAMETRO_INVALIDO,
				"Parte obrigatória ausente: " + ex.getRequestPartName(), request);
	}

	@ExceptionHandler(MultipartException.class)
	public ProblemDetail multipartInvalido(MultipartException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.CORPO_INVALIDO,
				"Requisição multipart inválida", request);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ProblemDetail rotaNaoEncontrada(NoResourceFoundException ex,
			HttpServletRequest request) {
		return ProblemaFactory.criar(CodigoErro.RECURSO_NAO_ENCONTRADO,
				"Rota não encontrada", request);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ProblemDetail integridade(DataIntegrityViolationException ex,
			HttpServletRequest request) {
		log.warn("Violação de integridade de dados", ex);
		return ProblemaFactory.criar(CodigoErro.CONFLITO,
				"A operação conflita com dados existentes", request);
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail erroInterno(Exception ex, HttpServletRequest request) {
		// Identificador da ocorrência: correlaciona a resposta com o stack trace
		// registrado no log, sem expor detalhes internos ao cliente.
		String traceId = UUID.randomUUID().toString();
		log.error("Erro não tratado [traceId={}]", traceId, ex);
		ProblemDetail problema = ProblemaFactory.criar(CodigoErro.ERRO_INTERNO,
				"Ocorreu um erro interno inesperado", request);
		problema.setProperty("traceId", traceId);
		return problema;
	}

}
