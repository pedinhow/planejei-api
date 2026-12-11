package br.edu.ufersa.planejei.bimestre.controller;

import br.edu.ufersa.planejei.bimestre.dto.BimestreMapper;
import br.edu.ufersa.planejei.bimestre.dto.BimestreRequest;
import br.edu.ufersa.planejei.bimestre.dto.BimestreResponse;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.service.BimestreService;
import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.common.web.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/**
 * Endpoints de bimestre.
 *
 * <p>Não há remoção: o ciclo de vida previsto é arquivar (o que também arquiva
 * os planos vinculados) e desarquivar/reabrir. A listagem é paginada e ordenada
 * por data de início decrescente por padrão.</p>
 */
@RestController
@RequestMapping("/api/v1/bimestres")
@Tag(name = "Bimestres")
public class BimestreController {

	private final BimestreService bimestreService;

	public BimestreController(BimestreService bimestreService) {
		this.bimestreService = bimestreService;
	}

	@GetMapping
	public PaginaResponse<BimestreResponse> listar(
			@PageableDefault(size = 20, sort = "dataInicio", direction = Sort.Direction.DESC)
			Pageable pageable,
			@UsuarioAtual UUID usuarioId) {
		return PaginaResponse.de(bimestreService.listarRespostas(usuarioId, pageable));
	}

	@GetMapping("/{id}")
	public BimestreResponse buscar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return bimestreService.buscarResposta(id, usuarioId);
	}

	@PostMapping
	public ResponseEntity<BimestreResponse> criar(
			@Valid @RequestBody BimestreRequest request,
			@UsuarioAtual UUID usuarioId) {
		Bimestre bimestre = bimestreService.criar(BimestreMapper.toCommand(request), usuarioId);
		BimestreResponse response = bimestreService.buscarResposta(bimestre.getId(), usuarioId);
		return ResponseEntity.created(URI.create("/api/v1/bimestres/" + bimestre.getId()))
				.body(response);
	}

	@PutMapping("/{id}")
	public BimestreResponse atualizar(
			@PathVariable UUID id,
			@Valid @RequestBody BimestreRequest request,
			@UsuarioAtual UUID usuarioId) {
		bimestreService.atualizar(id, BimestreMapper.toCommand(request), usuarioId);
		return bimestreService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/{id}/arquivar")
	public BimestreResponse arquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		bimestreService.arquivar(id, usuarioId);
		return bimestreService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/{id}/desarquivar")
	public BimestreResponse desarquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		bimestreService.desarquivar(id, usuarioId);
		return bimestreService.buscarResposta(id, usuarioId);
	}

}
