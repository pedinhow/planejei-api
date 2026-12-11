package br.edu.ufersa.planejei.bncc.controller;

import br.edu.ufersa.planejei.bncc.dto.ObjetoConhecimentoResumo;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.service.ObjetoConhecimentoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Catálogo de objetos de conhecimento da BNCC.
 *
 * <p>Apenas leitura. Os filtros são combináveis; sem filtros, a listagem devolve
 * todo o catálogo armazenado. {@code disciplinaId} filtra por componente
 * curricular, {@code eixo} pelos eixos da Computação e {@code ano} pelos objetos
 * mobilizados por habilidades daquele ano.</p>
 */
@RestController
@RequestMapping("/api/v1/bncc/objetos")
@Tag(name = "BNCC – objetos de conhecimento")
public class ObjetoConhecimentoController {

	private final ObjetoConhecimentoService objetoConhecimentoService;

	public ObjetoConhecimentoController(ObjetoConhecimentoService objetoConhecimentoService) {
		this.objetoConhecimentoService = objetoConhecimentoService;
	}

	@GetMapping
	public List<ObjetoConhecimentoResumo> listar(
			@RequestParam(required = false) TipoObjetoConhecimento tipo,
			@RequestParam(required = false) UUID disciplinaId,
			@RequestParam(required = false) String etapa,
			@RequestParam(required = false) Integer ano,
			@RequestParam(required = false) String eixo) {
		return objetoConhecimentoService.listarRespostas(tipo, disciplinaId, etapa, ano, eixo);
	}

	@GetMapping("/{id}")
	public ObjetoConhecimentoResumo buscar(@PathVariable UUID id) {
		return objetoConhecimentoService.buscarResposta(id);
	}

}
