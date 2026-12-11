package br.edu.ufersa.planejei.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Documentação global dos erros da API no OpenAPI.
 *
 * <p>Em vez de repetir {@code @ApiResponse} em cada controller, registra o
 * schema {@code Problema} e adiciona as respostas de erro comuns a todas as
 * operações. O formato segue o {@code ProblemDetail} (RFC 9457).</p>
 */
@Configuration
public class OpenApiErrosConfig {

	private static final String PROBLEMA = "Problema";
	private static final String BEARER = "bearerAuth";

	@Bean
	public OpenApiCustomizer errosCustomizer() {
		return openApi -> {
			registrarSchema(openApi);
			registrarSeguranca(openApi);
			adicionarRespostas(openApi);
		};
	}

	private void registrarSeguranca(OpenAPI openApi) {
		openApi.getComponents().addSecuritySchemes(BEARER,
				new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT"));
	}

	private void registrarSchema(OpenAPI openApi) {
		if (openApi.getComponents() == null) {
			openApi.setComponents(new Components());
		}

		ObjectSchema problema = new ObjectSchema();
		problema.addProperty("type", new StringSchema()
				.format("uri")
				.description("Sempre about:blank; o código estável está em 'codigo'")
				.example("about:blank"));
		problema.addProperty("title", new StringSchema()
				.example("Regra de negócio violada"));
		problema.addProperty("status", new IntegerSchema().example(400));
		problema.addProperty("detail", new StringSchema()
				.example("O plano está arquivado e não aceita alteração"));
		problema.addProperty("instance", new StringSchema()
				.format("uri")
				.example("/api/v1/planos/123"));
		problema.addProperty("codigo", new StringSchema()
				.example("REGRA_DE_NEGOCIO"));
		problema.addProperty("horario", new StringSchema().format("date-time"));
		problema.addProperty("traceId", new StringSchema()
				.description("Identificador da ocorrência; presente apenas em erros 500")
				.example("3f2c1a9e-6b1d-4c7a-9e2f-0a1b2c3d4e5f"));
		problema.addProperty("campos", new ArraySchema().items(campoSchema()));
		problema.required(List.of("type", "title", "status", "detail", "codigo", "horario"));

		openApi.getComponents().addSchemas(PROBLEMA, problema);
	}

	private Schema<?> campoSchema() {
		ObjectSchema campo = new ObjectSchema();
		campo.addProperty("campo", new StringSchema().example("titulo"));
		campo.addProperty("mensagem", new StringSchema()
				.example("O campo 'titulo' é obrigatório"));
		campo.required(List.of("campo", "mensagem"));
		return campo;
	}

	private void adicionarRespostas(OpenAPI openApi) {
		if (openApi.getPaths() == null) {
			return;
		}

		openApi.getPaths().forEach((caminho, item) -> item.readOperationsMap()
				.forEach((metodo, operacao) -> {
					ApiResponses respostas = operacao.getResponses() == null
							? new ApiResponses()
							: operacao.getResponses();

					adicionar(respostas, "400", "Requisição inválida");
					adicionar(respostas, "406", "Formato de resposta não suportado");
					adicionar(respostas, "500", "Erro interno");

					boolean publico = ehPublico(caminho);
					if (!publico) {
						adicionar(respostas, "401", "Não autenticado");
						operacao.addSecurityItem(new SecurityRequirement().addList(BEARER));
					}
					if (caminho.contains("{")) {
						adicionar(respostas, "404", "Recurso não encontrado");
					}
					if (metodo != HttpMethod.GET) {
						adicionar(respostas, "409", "Conflito com o estado atual");
					}
					if (!publico && (metodo == HttpMethod.POST || metodo == HttpMethod.PUT)) {
						adicionar(respostas, "403", "Acesso negado");
					}

					operacao.setResponses(respostas);
				}));
	}

	private static boolean ehPublico(String caminho) {
		return caminho.startsWith("/api/v1/auth")
				|| caminho.equals("/api/v1/status")
				|| caminho.startsWith("/api/v1/disciplinas")
				|| caminho.startsWith("/api/v1/bncc")
				|| caminho.startsWith("/actuator")
				|| caminho.startsWith("/api-docs")
				|| caminho.startsWith("/swagger-ui");
	}

	private void adicionar(ApiResponses respostas, String codigo, String descricao) {
		MediaType mediaType = new MediaType()
				.schema(new Schema<>().$ref("#/components/schemas/" + PROBLEMA));
		Content conteudo = new Content()
				.addMediaType(org.springframework.http.MediaType.APPLICATION_JSON_VALUE, mediaType);
		respostas.addApiResponse(codigo, new ApiResponse()
				.description(descricao)
				.content(conteudo));
	}

}
