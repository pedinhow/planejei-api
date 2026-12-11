package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.armazenamento.ArmazenamentoArquivos;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.ExclusaoCascataService;
import br.edu.ufersa.planejei.turma.repository.TurmaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Arquivos físicos na exclusão permanente (RF005): a remoção só acontece
 * depois do commit e não acontece em rollback.
 */
@ExtendWith(MockitoExtension.class)
class ExclusaoCascataArquivosTest {

	@Mock
	private TurmaRepository turmaRepository;

	@Mock
	private PlanoDeAulaRepository planoDeAulaRepository;

	@Mock
	private MaterialApoioRepository materialApoioRepository;

	@Mock
	private ArmazenamentoArquivos armazenamento;

	private ExclusaoCascataService service;
	private UUID usuarioId;
	private UUID escolaId;
	private UUID turmaId;
	private UUID planoId;

	@BeforeEach
	void setUp() {
		service = new ExclusaoCascataService(
				turmaRepository, planoDeAulaRepository, materialApoioRepository, armazenamento);
		usuarioId = UUID.randomUUID();
		escolaId = UUID.randomUUID();
		turmaId = UUID.randomUUID();
		planoId = UUID.randomUUID();
		TransactionSynchronizationManager.initSynchronization();
	}

	@AfterEach
	void tearDown() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void arquivosDaEscolaSaoRemovidosSomenteDepoisDoCommit() {
		when(materialApoioRepository.findCaminhosDaEscola(escolaId, usuarioId))
				.thenReturn(List.of("plano-1/a", "plano-2/b"));

		service.agendarRemocaoDosArquivosDaEscola(escolaId, usuarioId);
		verify(armazenamento, never()).remover(anyString());

		TransactionSynchronizationManager.getSynchronizations()
				.forEach(TransactionSynchronization::afterCommit);

		verify(armazenamento).remover("plano-1/a");
		verify(armazenamento).remover("plano-2/b");
	}

	@Test
	void arquivosDaEscolaSaoPreservadosEmRollback() {
		when(materialApoioRepository.findCaminhosDaEscola(escolaId, usuarioId))
				.thenReturn(List.of("plano-1/a"));

		service.agendarRemocaoDosArquivosDaEscola(escolaId, usuarioId);
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

		verify(armazenamento, never()).remover(anyString());
	}

	@Test
	void arquivosDaTurmaSaoRemovidosSomenteDepoisDoCommit() {
		when(materialApoioRepository.findCaminhosDaTurma(turmaId, usuarioId))
				.thenReturn(List.of("plano-3/c"));

		service.agendarRemocaoDosArquivosDaTurma(turmaId, usuarioId);
		verify(armazenamento, never()).remover(anyString());

		TransactionSynchronizationManager.getSynchronizations()
				.forEach(TransactionSynchronization::afterCommit);

		verify(armazenamento).remover("plano-3/c");
	}

	@Test
	void arquivosDoPlanoSaoRemovidosSomenteDepoisDoCommit() {
		when(materialApoioRepository.findCaminhosDoPlano(planoId, usuarioId))
				.thenReturn(List.of("plano-4/d", "plano-4/e"));

		service.agendarRemocaoDosArquivosDoPlano(planoId, usuarioId);
		verify(armazenamento, never()).remover(anyString());

		TransactionSynchronizationManager.getSynchronizations()
				.forEach(TransactionSynchronization::afterCommit);

		verify(armazenamento).remover("plano-4/d");
		verify(armazenamento).remover("plano-4/e");
	}

	@Test
	void arquivosDoPlanoSaoPreservadosEmRollback() {
		when(materialApoioRepository.findCaminhosDoPlano(planoId, usuarioId))
				.thenReturn(List.of("plano-5/f"));

		service.agendarRemocaoDosArquivosDoPlano(planoId, usuarioId);
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

		verify(armazenamento, never()).remover(anyString());
	}

}
