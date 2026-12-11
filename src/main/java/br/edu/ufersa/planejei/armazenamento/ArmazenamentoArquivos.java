package br.edu.ufersa.planejei.armazenamento;

import org.springframework.core.io.Resource;

import java.io.InputStream;

/**
 * Contrato de armazenamento dos materiais de apoio.
 *
 * <p>O banco guarda apenas o caminho relativo. A implementação concreta decide
 * onde o byte fica (disco local, S3, MinIO). Assim o restante da aplicação não
 * conhece detalhes de infraestrutura e a troca de destino não exige mudar
 * serviço, controller ou schema.</p>
 */
public interface ArmazenamentoArquivos {

	/**
	 * Grava o conteúdo no caminho relativo informado, criando diretórios.
	 */
	void salvar(String caminhoRelativo, InputStream conteudo);

	/**
	 * Lê o arquivo do caminho relativo.
	 *
	 * @throws br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException
	 *         quando o arquivo não existe no armazenamento
	 */
	Resource carregar(String caminhoRelativo);

	/**
	 * Remove o arquivo, se existir. A ausência não é erro.
	 */
	void remover(String caminhoRelativo);

}
