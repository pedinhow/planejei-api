package br.edu.ufersa.planejei.escola.controller;

import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.common.web.dto.ConfirmacaoExclusaoRequest;
import br.edu.ufersa.planejei.common.web.dto.ResumoExclusao;
import br.edu.ufersa.planejei.escola.dto.EscolaMapper;
import br.edu.ufersa.planejei.escola.dto.EscolaRequest;
import br.edu.ufersa.planejei.escola.dto.EscolaResponse;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.service.EscolaService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Endpoints de escola.
 *
 * <p>Toda operação é limitada ao professor identificado por {@link UsuarioAtual}.
 * A listagem aceita {@code estado=ativos} (padrão) ou {@code estado=arquivados}.
 * A exclusão permanente com dependentes exige confirmação no corpo.</p>
 */
@RestController
@RequestMapping("/api/v1/escolas")
@Tag(name = "Escolas")
public class EscolaController {

	private final EscolaService escolaService;

	public EscolaController(EscolaService escolaService) {
		this.escolaService = escolaService;
	}

	@GetMapping
	public List<EscolaResponse> listar(
			@RequestParam(defaultValue = "ativos") String estado,
			@UsuarioAtual UUID usuarioId) {
		return escolaService.listarRespostas(usuarioId, estado);
	}

	@GetMapping("/{id}")
	public EscolaResponse buscar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return escolaService.buscarResposta(id, usuarioId);
	}

	@GetMapping("/{id}/resumo-exclusao")
	public ResumoExclusao resumoExclusao(
			@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return escolaService.resumoExclusao(id, usuarioId);
	}

	@PostMapping
	public ResponseEntity<EscolaResponse> criar(
			@Valid @RequestBody EscolaRequest request,
			@UsuarioAtual UUID usuarioId) {
		Escola escola = escolaService.criar(EscolaMapper.toCommand(request), usuarioId);
		EscolaResponse response = escolaService.buscarResposta(escola.getId(), usuarioId);
		return ResponseEntity.created(URI.create("/api/v1/escolas/" + escola.getId()))
				.body(response);
	}

	@PutMapping("/{id}")
	public EscolaResponse atualizar(
			@PathVariable UUID id,
			@Valid @RequestBody EscolaRequest request,
			@UsuarioAtual UUID usuarioId) {
		escolaService.atualizar(id, EscolaMapper.toCommand(request), usuarioId);
		return escolaService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/{id}/arquivar")
	public EscolaResponse arquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return EscolaMapper.toResponse(escolaService.arquivar(id, usuarioId));
	}

	@PostMapping("/{id}/desarquivar")
	public EscolaResponse desarquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return EscolaMapper.toResponse(escolaService.desarquivar(id, usuarioId));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remover(
			@PathVariable UUID id,
			@RequestBody(required = false) ConfirmacaoExclusaoRequest confirmacao,
			@UsuarioAtual UUID usuarioId) {
		escolaService.remover(id, usuarioId, confirmacao != null && confirmacao.confirmado());
	}

}
