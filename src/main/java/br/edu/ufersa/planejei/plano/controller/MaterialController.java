package br.edu.ufersa.planejei.plano.controller;

import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.plano.dto.MaterialMapper;
import br.edu.ufersa.planejei.plano.dto.MaterialResumo;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.service.ArquivoMaterial;
import br.edu.ufersa.planejei.plano.service.MaterialApoioService;
import br.edu.ufersa.planejei.plano.service.command.DadosMaterialCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Endpoints dos materiais de apoio do plano (RF022).
 *
 * <p>O upload usa {@code multipart/form-data} com a parte {@code arquivo}. A
 * listagem devolve apenas metadados; o download é um endpoint separado, com o
 * mesmo controle de dono do plano.</p>
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Materiais")
public class MaterialController {

	private final MaterialApoioService materialApoioService;

	public MaterialController(MaterialApoioService materialApoioService) {
		this.materialApoioService = materialApoioService;
	}

	@GetMapping("/planos/{planoId}/materiais")
	public List<MaterialResumo> listar(@PathVariable UUID planoId,
			@UsuarioAtual UUID usuarioId) {
		return materialApoioService.listarRespostas(planoId, usuarioId);
	}

	@GetMapping("/planos/{planoId}/materiais/{materialId}")
	public MaterialResumo buscar(@PathVariable UUID planoId,
			@PathVariable UUID materialId,
			@UsuarioAtual UUID usuarioId) {
		return materialApoioService.buscarResposta(planoId, materialId, usuarioId);
	}

	@PostMapping(value = "/planos/{planoId}/materiais",
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Anexa um material de apoio ao plano",
			responses = @ApiResponse(responseCode = "413",
					description = "Arquivo acima do limite permitido"))
	public ResponseEntity<MaterialResumo> enviar(@PathVariable UUID planoId,
			@RequestPart("arquivo") MultipartFile arquivo,
			@UsuarioAtual UUID usuarioId) {
		MaterialApoio material = materialApoioService.adicionar(
				planoId, toCommand(arquivo), usuarioId);
		MaterialResumo response = MaterialMapper.toResumo(material);
		return ResponseEntity.created(URI.create(
						"/api/v1/planos/" + planoId + "/materiais/" + response.id()))
				.body(response);
	}

	@GetMapping("/planos/{planoId}/materiais/{materialId}/download")
	public ResponseEntity<Resource> baixar(@PathVariable UUID planoId,
			@PathVariable UUID materialId,
			@UsuarioAtual UUID usuarioId) {
		ArquivoMaterial arquivo = materialApoioService.baixar(planoId, materialId, usuarioId);
		MaterialApoio material = arquivo.material();

		ContentDisposition disposicao = ContentDisposition.attachment()
				.filename(material.getNomeOriginal(), StandardCharsets.UTF_8)
				.build();

		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(material.getContentType()))
				.contentLength(material.getTamanho())
				.header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
				.header("X-Content-Type-Options", "nosniff")
				.cacheControl(CacheControl.noStore())
				.body(arquivo.conteudo());
	}

	@DeleteMapping("/planos/{planoId}/materiais/{materialId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remover(@PathVariable UUID planoId,
			@PathVariable UUID materialId,
			@UsuarioAtual UUID usuarioId) {
		materialApoioService.remover(planoId, materialId, usuarioId);
	}

	private static DadosMaterialCommand toCommand(MultipartFile arquivo) {
		try {
			return new DadosMaterialCommand(
					arquivo.getOriginalFilename(),
					arquivo.getContentType(),
					arquivo.getSize(),
					arquivo.getInputStream());
		} catch (IOException ex) {
			throw new UncheckedIOException("Falha ao ler o arquivo enviado", ex);
		}
	}

}
