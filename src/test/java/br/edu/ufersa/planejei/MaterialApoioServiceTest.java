package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.armazenamento.ArmazenamentoArquivos;
import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.config.UploadProperties;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.MaterialApoioService;
import br.edu.ufersa.planejei.plano.service.command.DadosMaterialCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.unit.DataSize;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifica a amarração entre o arquivo e a transação de banco.
 *
 * <p>Os testes de integração são transacionais e não disparam os callbacks de
 * commit/rollback do Spring. Aqui a sincronização é iniciada manualmente e os
 * callbacks são executados para simular os dois desfechos.</p>
 */
@ExtendWith(MockitoExtension.class)
class MaterialApoioServiceTest {

	@Mock
	private MaterialApoioRepository materialApoioRepository;

	@Mock
	private PlanoDeAulaRepository planoDeAulaRepository;

	@Mock
	private ArmazenamentoArquivos armazenamento;

	@Mock
	private LogAuditoriaService logAuditoriaService;

	private MaterialApoioService service;
	private UUID usuarioId;
	private UUID planoId;
	private PlanoDeAula plano;

	@BeforeEach
	void setUp() {
		service = new MaterialApoioService(
				materialApoioRepository,
				planoDeAulaRepository,
				armazenamento,
				new UploadProperties("./target/test-uploads", DataSize.ofMegabytes(10)),
				logAuditoriaService);

		usuarioId = UUID.randomUUID();
		planoId = UUID.randomUUID();
		plano = new PlanoDeAula();
		ReflectionTestUtils.setField(plano, "id", planoId);
		plano.setStatus(StatusPlanoDeAula.RASCUNHO);

		when(planoDeAulaRepository.findByIdAndUsuarioId(planoId, usuarioId))
				.thenReturn(Optional.of(plano));
		TransactionSynchronizationManager.initSynchronization();
	}

	@AfterEach
	void tearDown() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void uploadRemoveArquivoQuandoTransacaoFalha() {
		MaterialApoio material = service.adicionar(planoId, comando(), usuarioId);

		assertThat(material.getCaminho()).isNotBlank();
		concluirTransacao(TransactionSynchronization.STATUS_ROLLED_BACK);

		verify(armazenamento).remover(material.getCaminho());
	}

	@Test
	void uploadMantemArquivoQuandoTransacaoConfirma() {
		MaterialApoio material = service.adicionar(planoId, comando(), usuarioId);

		concluirTransacao(TransactionSynchronization.STATUS_COMMITTED);

		verify(armazenamento, never()).remover(material.getCaminho());
	}

	@Test
	void remocaoRemoveArquivoSomenteDepoisDoCommit() {
		MaterialApoio material = materialExistente();

		service.remover(planoId, material.getId(), usuarioId);
		verify(armazenamento, never()).remover(anyString());

		executarAfterCommit();
		verify(armazenamento).remover(material.getCaminho());
	}

	@Test
	void remocaoMantemArquivoQuandoTransacaoFalha() {
		MaterialApoio material = materialExistente();

		service.remover(planoId, material.getId(), usuarioId);
		concluirTransacao(TransactionSynchronization.STATUS_ROLLED_BACK);

		verify(armazenamento, never()).remover(anyString());
	}

	private DadosMaterialCommand comando() {
		return new DadosMaterialCommand("plano.pdf", "application/pdf", 3,
				new ByteArrayInputStream(new byte[]{1, 2, 3}));
	}

	private MaterialApoio materialExistente() {
		MaterialApoio material = new MaterialApoio();
		UUID materialId = UUID.randomUUID();
		ReflectionTestUtils.setField(material, "id", materialId);
		material.setNomeOriginal("plano.pdf");
		material.setContentType("application/pdf");
		material.setTamanho(3);
		material.setCaminho(planoId + "/" + UUID.randomUUID());
		material.setPlanoDeAula(plano);
		plano.getMateriais().add(material);
		when(materialApoioRepository.findById(materialId)).thenReturn(Optional.of(material));
		return material;
	}

	private static void concluirTransacao(int status) {
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(sincronizacao -> sincronizacao.afterCompletion(status));
	}

	private static void executarAfterCommit() {
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(TransactionSynchronization::afterCommit);
	}

}
