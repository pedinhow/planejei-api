package br.edu.ufersa.planejei.bncc.controller;

import br.edu.ufersa.planejei.bncc.dto.HabilidadeResumo;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.service.HabilidadeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Catálogo de habilidades da BNCC.
 *
 * <p>Apenas leitura. Além dos filtros originais (tipo, objeto, etapa e ano),
 * aceita {@code disciplinaId} (componente curricular derivado dos objetos) e
 * {@code eixo} para as habilidades de Computação.</p>
 */
@RestController
@RequestMapping("/api/v1/bncc/habilidades")
@Tag(name = "BNCC – habilidades")
public class HabilidadeController {

	private final HabilidadeService habilidadeService;

	public HabilidadeController(HabilidadeService habilidadeService) {
		this.habilidadeService = habilidadeService;
	}

	@GetMapping
	public List<HabilidadeResumo> listar(
			@RequestParam(required = false) TipoObjetoConhecimento tipo,
			@RequestParam(required = false) UUID objetoId,
			@RequestParam(required = false) UUID disciplinaId,
			@RequestParam(required = false) String etapa,
			@RequestParam(required = false) Integer ano,
			@RequestParam(required = false) String eixo) {
		return habilidadeService.listarRespostas(
				tipo, objetoId, disciplinaId, etapa, ano, eixo);
	}

	@GetMapping("/{id}")
	public HabilidadeResumo buscar(@PathVariable UUID id) {
		return habilidadeService.buscarResposta(id);
	}

}
