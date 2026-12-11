package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.armazenamento.ArquivoTransacional;
import br.edu.ufersa.planejei.armazenamento.ArmazenamentoArquivos;
import br.edu.ufersa.planejei.common.web.dto.ResumoExclusao;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.turma.repository.TurmaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Apoio à exclusão permanente de escolas e turmas (RF005).
 *
 * <p>O banco remove os metadados em cascata, mas não sabe lidar com os bytes
 * dos materiais. Este serviço coleta os caminhos físicos antes da exclusão e
 * agenda a remoção somente depois do commit, usando os utilitários já
 * existentes em {@code armazenamento}. Assim, um rollback preserva os
 * arquivos e a linha que aponta para eles.</p>
 */
@Service
public class ExclusaoCascataService {

	private final TurmaRepository turmaRepository;
	private final PlanoDeAulaRepository planoDeAulaRepository;
	private final MaterialApoioRepository materialApoioRepository;
	private final ArmazenamentoArquivos armazenamento;

	public ExclusaoCascataService(TurmaRepository turmaRepository,
			PlanoDeAulaRepository planoDeAulaRepository,
			MaterialApoioRepository materialApoioRepository,
			ArmazenamentoArquivos armazenamento) {
		this.turmaRepository = turmaRepository;
		this.planoDeAulaRepository = planoDeAulaRepository;
		this.materialApoioRepository = materialApoioRepository;
		this.armazenamento = armazenamento;
	}

	@Transactional(readOnly = true)
	public ResumoExclusao resumoDaEscola(UUID escolaId, UUID usuarioId) {
		return new ResumoExclusao(
				turmaRepository.countByEscolaId(escolaId),
				planoDeAulaRepository.countByTurmaEscolaId(escolaId),
				materialApoioRepository.countByPlanoDeAulaTurmaEscolaId(escolaId));
	}

	@Transactional(readOnly = true)
	public ResumoExclusao resumoDaTurma(UUID turmaId, UUID usuarioId) {
		return new ResumoExclusao(
				0,
				planoDeAulaRepository.countByTurmaId(turmaId),
				materialApoioRepository.countByPlanoDeAulaTurmaId(turmaId));
	}

	/**
	 * Agenda a remoção física de todos os materiais de uma escola. Deve ser
	 * chamado dentro da transação que exclui a escola, antes do commit.
	 */
	public void agendarRemocaoDosArquivosDaEscola(UUID escolaId, UUID usuarioId) {
		agendar(materialApoioRepository.findCaminhosDaEscola(escolaId, usuarioId));
	}

	public void agendarRemocaoDosArquivosDaTurma(UUID turmaId, UUID usuarioId) {
		agendar(materialApoioRepository.findCaminhosDaTurma(turmaId, usuarioId));
	}

	/** Agenda a remoção física dos arquivos de um plano após o commit. */
	public void agendarRemocaoDosArquivosDoPlano(UUID planoId, UUID usuarioId) {
		agendar(materialApoioRepository.findCaminhosDoPlano(planoId, usuarioId));
	}

	private void agendar(List<String> caminhos) {
		for (String caminho : caminhos) {
			ArquivoTransacional.removerAposCommit(armazenamento, caminho);
		}
	}

}
