package br.edu.ufersa.planejei.plano.controller;

import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.common.web.dto.PaginaResponse;
import br.edu.ufersa.planejei.plano.dto.PlanoMapper;
import br.edu.ufersa.planejei.plano.dto.PlanoRequest;
import br.edu.ufersa.planejei.plano.dto.PlanoResumoResponse;
import br.edu.ufersa.planejei.plano.dto.PlanoResponse;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.service.PlanoDeAulaService;
import br.edu.ufersa.planejei.plano.service.command.FiltroPlanoCommand;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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
import java.time.LocalDate;
import java.util.UUID;

/**
 * Endpoints de plano de aula.
 *
 * <p>A listagem aceita os mesmos filtros combináveis do serviço e devolve
 * apenas o resumo. O detalhe devolve o plano completo, incluindo objetos de
 * conhecimento e habilidades, para leitura e reutilização do recurso.</p>
 */
@RestController
@RequestMapping("/api/v1/planos")
@Tag(name = "Planos de aula")
public class PlanoDeAulaController {

	private final PlanoDeAulaService planoDeAulaService;

	public PlanoDeAulaController(PlanoDeAulaService planoDeAulaService) {
		this.planoDeAulaService = planoDeAulaService;
	}

	@GetMapping
	public PaginaResponse<PlanoResumoResponse> listar(
			@RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
			@RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
			@RequestParam(required = false) UUID turmaId,
			@RequestParam(required = false) UUID escolaId,
			@RequestParam(required = false) UUID bimestreId,
			@RequestParam(required = false) StatusPlanoDeAula status,
			@RequestParam(required = false) String q,
			@PageableDefault(size = 20, sort = {"dataExecucao", "criadoEm"},
					direction = Sort.Direction.DESC) Pageable pageable,
			@UsuarioAtual UUID usuarioId) {
		FiltroPlanoCommand filtro = new FiltroPlanoCommand(
				dataInicio, dataFim, turmaId, escolaId, bimestreId, status, q);
		return PaginaResponse.de(
				planoDeAulaService.listarRespostas(filtro, pageable, usuarioId));
	}

	@GetMapping("/{id}")
	public PlanoResponse buscar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return planoDeAulaService.buscarResposta(id, usuarioId);
	}

	@PostMapping
	public ResponseEntity<PlanoResponse> criar(
			@Valid @RequestBody PlanoRequest request,
			@UsuarioAtual UUID usuarioId) {
		PlanoDeAula plano = planoDeAulaService.criar(PlanoMapper.toCommand(request), usuarioId);
		PlanoResponse response = planoDeAulaService.buscarResposta(plano.getId(), usuarioId);
		return ResponseEntity.created(URI.create("/api/v1/planos/" + plano.getId()))
				.body(response);
	}

	@PutMapping("/{id}")
	public PlanoResponse atualizar(
			@PathVariable UUID id,
			@Valid @RequestBody PlanoRequest request,
			@UsuarioAtual UUID usuarioId) {
		planoDeAulaService.atualizar(id, PlanoMapper.toCommand(request), usuarioId);
		return planoDeAulaService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/{id}/arquivar")
	public PlanoResponse arquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		planoDeAulaService.arquivar(id, usuarioId);
		return planoDeAulaService.buscarResposta(id, usuarioId);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remover(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		planoDeAulaService.remover(id, usuarioId);
	}

}
