package br.edu.ufersa.planejei.armazenamento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Amarra a remoção de arquivos ao resultado da transação de banco.
 *
 * <p>O banco e o disco não participam da mesma transação. Sem esses callbacks,
 * uma falha de commit depois da gravação deixa um arquivo órfão, e um rollback
 * depois da remoção deixa a linha no banco apontando para um arquivo que não
 * existe mais.</p>
 *
 * <p>Fora de uma transação sincronizada, o comportamento é o mais seguro:
 * {@link #removerAposCommit} remove imediatamente (não há commit futuro para
 * esperar) e {@link #removerSeRollback} não faz nada (não há rollback futuro
 * para desfazer).</p>
 */
public final class ArquivoTransacional {

	private static final Logger log = LoggerFactory.getLogger(ArquivoTransacional.class);

	private ArquivoTransacional() {
	}

	/**
	 * Remove o arquivo se a transação corrente terminar em rollback.
	 */
	public static void removerSeRollback(ArmazenamentoArquivos armazenamento,
			String caminho) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(
				new TransactionSynchronization() {
					@Override
					public void afterCompletion(int status) {
						if (status == STATUS_ROLLED_BACK) {
							removerComLog(armazenamento, caminho);
						}
					}
				});
	}

	/**
	 * Remove o arquivo somente depois do commit. Se a transação falhar, o
	 * arquivo continua disponível para a linha que foi restaurada.
	 */
	public static void removerAposCommit(ArmazenamentoArquivos armazenamento,
			String caminho) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			removerComLog(armazenamento, caminho);
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(
				new TransactionSynchronization() {
					@Override
					public void afterCommit() {
						removerComLog(armazenamento, caminho);
					}
				});
	}

	private static void removerComLog(ArmazenamentoArquivos armazenamento, String caminho) {
		try {
			armazenamento.remover(caminho);
		} catch (RuntimeException ex) {
			// O commit já aconteceu; não adianta propagar e quebrar a resposta.
			// O arquivo fica como órfão e o log permite a limpeza posterior.
			log.warn("Falha ao remover arquivo do armazenamento: {}", caminho, ex);
		}
	}

}
