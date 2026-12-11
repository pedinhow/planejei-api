package br.edu.ufersa.planejei.escola.service;

import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.ParametroInvalidoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.common.web.dto.ResumoExclusao;
import br.edu.ufersa.planejei.escola.dto.EscolaMapper;
import br.edu.ufersa.planejei.escola.dto.EscolaResponse;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.repository.EscolaRepository;
import br.edu.ufersa.planejei.escola.service.command.DadosEscolaCommand;
import br.edu.ufersa.planejei.plano.service.ExclusaoCascataService;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regras de escola.
 *
 * <p>Ao criar uma escola, o professor autenticado se torna o dono dela. Cada
 * escola pertence a um único professor; por isso toda consulta passa por
 * {@link EscolaRepository#findByIdAndUsuarioId}. Arquivar esconde a escola das
 * listagens ativas sem alterar o campo individual das turmas; a exclusão
 * permanente exige confirmação explícita quando há registros associados.</p>
 */
@Service
public class EscolaService {

	private final EscolaRepository escolaRepository;
	private final UsuarioRepository usuarioRepository;
	private final ExclusaoCascataService exclusaoCascataService;
	private final LogAuditoriaService logAuditoriaService;

	public EscolaService(EscolaRepository escolaRepository,
			UsuarioRepository usuarioRepository,
			ExclusaoCascataService exclusaoCascataService,
			LogAuditoriaService logAuditoriaService) {
		this.escolaRepository = escolaRepository;
		this.usuarioRepository = usuarioRepository;
		this.exclusaoCascataService = exclusaoCascataService;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional(readOnly = true)
	public List<Escola> listar(UUID usuarioId) {
		return escolaRepository.findByUsuarioIdAndArquivadoFalse(usuarioId);
	}

	@Transactional(readOnly = true)
	public List<Escola> listar(UUID usuarioId, String estado) {
		return switch (estado.toLowerCase()) {
			case "ativos", "ativas" -> escolaRepository.findByUsuarioIdAndArquivadoFalse(usuarioId);
			case "arquivados", "arquivadas" -> escolaRepository.findByUsuarioIdAndArquivadoTrue(usuarioId);
			default -> throw new ParametroInvalidoException(
					"Estado inválido: " + estado + ". Use 'ativos' ou 'arquivados'");
		};
	}

	@Transactional(readOnly = true)
	public List<Escola> listarArquivadas(UUID usuarioId) {
		return escolaRepository.findByUsuarioIdAndArquivadoTrue(usuarioId);
	}

	@Transactional(readOnly = true)
	public Escola buscar(UUID escolaId, UUID usuarioId) {
		return escolaRepository.findByIdAndUsuarioId(escolaId, usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Escola não encontrada"));
	}

	@Transactional(readOnly = true)
	public List<EscolaResponse> listarRespostas(UUID usuarioId) {
		return listar(usuarioId).stream().map(EscolaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<EscolaResponse> listarRespostas(UUID usuarioId, String estado) {
		return listar(usuarioId, estado).stream().map(EscolaMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public EscolaResponse buscarResposta(UUID escolaId, UUID usuarioId) {
		return EscolaMapper.toResponse(buscar(escolaId, usuarioId));
	}

	@Transactional
	public Escola criar(DadosEscolaCommand comando, UUID usuarioId) {
		exigirTexto(comando.nome(), "nome");
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));

		Escola escola = new Escola();
		escola.setUsuario(usuario);
		aplicar(escola, comando);
		return escolaRepository.save(escola);
	}

	@Transactional
	public Escola atualizar(UUID escolaId, DadosEscolaCommand comando, UUID usuarioId) {
		exigirTexto(comando.nome(), "nome");
		Escola escola = buscar(escolaId, usuarioId);
		aplicar(escola, comando);
		return escola;
	}

	@Transactional
	public Escola arquivar(UUID escolaId, UUID usuarioId) {
		Escola escola = buscar(escolaId, usuarioId);
		escola.setArquivado(true);
		logAuditoriaService.registrar(usuarioId, "ARQUIVAR", "Escola", escolaId,
				Map.of("nome", escola.getNome()));
		return escola;
	}

	@Transactional
	public Escola desarquivar(UUID escolaId, UUID usuarioId) {
		Escola escola = buscar(escolaId, usuarioId);
		escola.setArquivado(false);
		logAuditoriaService.registrar(usuarioId, "DESARQUIVAR", "Escola", escolaId,
				Map.of("nome", escola.getNome()));
		return escola;
	}

	@Transactional(readOnly = true)
	public ResumoExclusao resumoExclusao(UUID escolaId, UUID usuarioId) {
		buscar(escolaId, usuarioId);
		return exclusaoCascataService.resumoDaEscola(escolaId, usuarioId);
	}

	/**
	 * Compatibilidade com chamadas internas e testes que não informam
	 * confirmação: dependentes bloqueiam a exclusão com conflito. A API usa
	 * sempre a sobrecarga com confirmação explícita.
	 */
	@Transactional
	public void remover(UUID escolaId, UUID usuarioId) {
		Escola escola = buscar(escolaId, usuarioId);
		ResumoExclusao resumo = exclusaoCascataService.resumoDaEscola(escolaId, usuarioId);
		if (resumo.temDependentes()) {
			throw new br.edu.ufersa.planejei.common.exception.ConflitoException(
					"A escola possui turmas e não pode ser removida");
		}
		exclusaoCascataService.agendarRemocaoDosArquivosDaEscola(escolaId, usuarioId);
		escolaRepository.delete(escola);
	}

	@Transactional
	public void remover(UUID escolaId, UUID usuarioId, boolean confirmado) {
		Escola escola = buscar(escolaId, usuarioId);
		ResumoExclusao resumo = exclusaoCascataService.resumoDaEscola(escolaId, usuarioId);

		if (resumo.turmas() > 0) {
			throw new ConflitoException(
					"A escola possui " + resumo.turmas()
							+ " turma(s) vinculada(s). Exclua as turmas individualmente "
							+ "antes de excluir a escola.");
		}
		if (resumo.temDependentes()) {
			throw new ConflitoException(
					"A escola possui planos ou materiais vinculados. Trate os registros "
							+ "individualmente antes de excluir a escola.");
		}

		exclusaoCascataService.agendarRemocaoDosArquivosDaEscola(escolaId, usuarioId);
		escolaRepository.delete(escola);
		logAuditoriaService.registrar(usuarioId, "REMOVER", "Escola", escolaId,
				Map.of("nome", escola.getNome()));
	}

	private static void aplicar(Escola escola, DadosEscolaCommand comando) {
		escola.setNome(comando.nome().trim());
		escola.setEndereco(comando.endereco());
		escola.setTelefone(comando.telefone());
		escola.setEmailContato(comando.emailContato());
	}

	private static void exigirTexto(String valor, String campo) {
		if (valor == null || valor.isBlank()) {
			throw new RegraDeNegocioException("O campo '" + campo + "' é obrigatório");
		}
	}

}
