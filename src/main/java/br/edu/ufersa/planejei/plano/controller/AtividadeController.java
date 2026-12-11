package br.edu.ufersa.planejei.plano.controller;

import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.plano.dto.AtividadeMapper;
import br.edu.ufersa.planejei.plano.dto.AtividadeRequest;
import br.edu.ufersa.planejei.plano.dto.AtividadeResponse;
import br.edu.ufersa.planejei.plano.dto.SugestaoAtividadeResponse;
import br.edu.ufersa.planejei.plano.service.AtividadeService;
import br.edu.ufersa.planejei.plano.service.CatalogoSugestoesService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Endpoints de atividade.
 *
 * <p>A criação e a listagem ficam aninhadas ao plano, deixando explícito o
 * vínculo. A atualização, a busca e a remoção usam o recurso direto, pois o
 * identificador da atividade já é único.</p>
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Atividades")
public class AtividadeController {

	private final AtividadeService atividadeService;
	private final CatalogoSugestoesService catalogoSugestoesService;

	public AtividadeController(AtividadeService atividadeService,
			CatalogoSugestoesService catalogoSugestoesService) {
		this.atividadeService = atividadeService;
		this.catalogoSugestoesService = catalogoSugestoesService;
	}

	/**
	 * Catálogo inicial de sugestões. Rota pública de leitura: são textos
	 * genéricos do próprio projeto, sem vínculo com contas ou planos.
	 */
	@GetMapping("/atividades-sugeridas")
	public List<SugestaoAtividadeResponse> listarSugestoes() {
		return catalogoSugestoesService.listar();
	}

	@GetMapping("/planos/{planoId}/atividades")
	public List<AtividadeResponse> listar(
			@PathVariable UUID planoId,
			@UsuarioAtual UUID usuarioId) {
		return atividadeService.listarRespostas(planoId, usuarioId);
	}

	@GetMapping("/atividades/{id}")
	public AtividadeResponse buscar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return atividadeService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/planos/{planoId}/atividades")
	public ResponseEntity<AtividadeResponse> criar(
			@PathVariable UUID planoId,
			@Valid @RequestBody AtividadeRequest request,
			@UsuarioAtual UUID usuarioId) {
		AtividadeResponse response = atividadeService.adicionarResposta(
				planoId, AtividadeMapper.toCommand(request), usuarioId);
		return ResponseEntity.created(URI.create("/api/v1/atividades/" + response.id()))
				.body(response);
	}

	@PutMapping("/atividades/{id}")
	public AtividadeResponse atualizar(
			@PathVariable UUID id,
			@Valid @RequestBody AtividadeRequest request,
			@UsuarioAtual UUID usuarioId) {
		return atividadeService.atualizarResposta(
				id, AtividadeMapper.toCommand(request), usuarioId);
	}

	@DeleteMapping("/atividades/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remover(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		atividadeService.remover(id, usuarioId);
	}

}
