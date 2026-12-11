package br.edu.ufersa.planejei.turma.controller;

import br.edu.ufersa.planejei.common.web.UsuarioAtual;
import br.edu.ufersa.planejei.common.web.dto.ConfirmacaoExclusaoRequest;
import br.edu.ufersa.planejei.common.web.dto.ResumoExclusao;
import br.edu.ufersa.planejei.turma.dto.NovaTurmaRequest;
import br.edu.ufersa.planejei.turma.dto.TurmaMapper;
import br.edu.ufersa.planejei.turma.dto.TurmaRequest;
import br.edu.ufersa.planejei.turma.dto.TurmaResponse;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.service.TurmaService;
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
 * Endpoints de turma.
 *
 * <p>A criação fica aninhada à escola para deixar explícito o vínculo. A
 * listagem aceita {@code estado=ativos} (padrão) ou {@code estado=arquivados}.
 * A exclusão permanente com dependentes exige confirmação no corpo.</p>
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Turmas")
public class TurmaController {

	private final TurmaService turmaService;

	public TurmaController(TurmaService turmaService) {
		this.turmaService = turmaService;
	}

	@GetMapping("/turmas")
	public List<TurmaResponse> listar(
			@RequestParam(defaultValue = "ativos") String estado,
			@UsuarioAtual UUID usuarioId) {
		return turmaService.listarRespostas(usuarioId, estado);
	}

	@GetMapping("/escolas/{escolaId}/turmas")
	public List<TurmaResponse> listarPorEscola(
			@PathVariable UUID escolaId,
			@UsuarioAtual UUID usuarioId) {
		return turmaService.listarRespostasPorEscola(escolaId, usuarioId);
	}

	@GetMapping("/turmas/{id}")
	public TurmaResponse buscar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return turmaService.buscarResposta(id, usuarioId);
	}

	@GetMapping("/turmas/{id}/resumo-exclusao")
	public ResumoExclusao resumoExclusao(
			@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		return turmaService.resumoExclusao(id, usuarioId);
	}

	@PostMapping("/escolas/{escolaId}/turmas")
	public ResponseEntity<TurmaResponse> criar(
			@PathVariable UUID escolaId,
			@Valid @RequestBody NovaTurmaRequest request,
			@UsuarioAtual UUID usuarioId) {
		Turma turma = turmaService.criar(TurmaMapper.toCommand(request, escolaId), usuarioId);
		TurmaResponse response = turmaService.buscarResposta(turma.getId(), usuarioId);
		return ResponseEntity.created(URI.create("/api/v1/turmas/" + turma.getId()))
				.body(response);
	}

	@PutMapping("/turmas/{id}")
	public TurmaResponse atualizar(
			@PathVariable UUID id,
			@Valid @RequestBody TurmaRequest request,
			@UsuarioAtual UUID usuarioId) {
		turmaService.atualizar(id, TurmaMapper.toCommand(request), usuarioId);
		return turmaService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/turmas/{id}/arquivar")
	public TurmaResponse arquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		turmaService.arquivar(id, usuarioId);
		return turmaService.buscarResposta(id, usuarioId);
	}

	@PostMapping("/turmas/{id}/desarquivar")
	public TurmaResponse desarquivar(@PathVariable UUID id, @UsuarioAtual UUID usuarioId) {
		turmaService.desarquivar(id, usuarioId);
		return turmaService.buscarResposta(id, usuarioId);
	}

	@DeleteMapping("/turmas/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remover(
			@PathVariable UUID id,
			@RequestBody(required = false) ConfirmacaoExclusaoRequest confirmacao,
			@UsuarioAtual UUID usuarioId) {
		turmaService.remover(id, usuarioId, confirmacao != null && confirmacao.confirmado());
	}

}
