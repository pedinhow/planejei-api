package br.edu.ufersa.planejei.disciplina.controller;

import br.edu.ufersa.planejei.disciplina.dto.DisciplinaResponse;
import br.edu.ufersa.planejei.disciplina.service.DisciplinaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Endpoints de disciplina.
 *
 * <p>Disciplina é dado de referência: a API expõe apenas leitura. O cadastro
 * de novas disciplinas fica fora do escopo desta versão.</p>
 */
@RestController
@RequestMapping("/api/v1/disciplinas")
@Tag(name = "Disciplinas")
public class DisciplinaController {

	private final DisciplinaService disciplinaService;

	public DisciplinaController(DisciplinaService disciplinaService) {
		this.disciplinaService = disciplinaService;
	}

	@GetMapping
	public List<DisciplinaResponse> listar() {
		return disciplinaService.listarRespostas();
	}

	@GetMapping("/{id}")
	public DisciplinaResponse buscar(@PathVariable UUID id) {
		return disciplinaService.buscarResposta(id);
	}

}
