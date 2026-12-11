package br.edu.ufersa.planejei.armazenamento;

import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Armazenamento em disco local.
 *
 * <p>O caminho relativo vem do banco e é sempre composto por UUIDs gerados pela
 * aplicação, nunca pelo nome enviado pelo cliente. Ainda assim,
 * {@link #resolver(String)} normaliza e confere se o destino continua dentro da
 * raiz, como defesa contra travessia de diretório.</p>
 */
public class ArmazenamentoDiscoLocal implements ArmazenamentoArquivos {

	private static final Logger log = LoggerFactory.getLogger(ArmazenamentoDiscoLocal.class);

	private final Path raiz;

	public ArmazenamentoDiscoLocal(String diretorio) {
		this.raiz = Paths.get(diretorio).toAbsolutePath().normalize();
	}

	@Override
	public void salvar(String caminhoRelativo, InputStream conteudo) {
		Path destino = resolver(caminhoRelativo);
		try {
			Files.createDirectories(destino.getParent());
			Files.copy(conteudo, destino, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException ex) {
			throw new UncheckedIOException("Falha ao gravar arquivo no armazenamento", ex);
		}
	}

	@Override
	public Resource carregar(String caminhoRelativo) {
		Path arquivo = resolver(caminhoRelativo);
		if (!Files.isRegularFile(arquivo)) {
			throw new RecursoNaoEncontradoException(
					"Arquivo do material não encontrado no armazenamento");
		}
		return new PathResource(arquivo);
	}

	@Override
	public void remover(String caminhoRelativo) {
		try {
			Files.deleteIfExists(resolver(caminhoRelativo));
		} catch (IOException ex) {
			log.warn("Não foi possível remover o arquivo " + caminhoRelativo, ex);
		}
	}

	private Path resolver(String caminhoRelativo) {
		Path destino = raiz.resolve(caminhoRelativo).normalize();
		if (!destino.startsWith(raiz)) {
			throw new IllegalArgumentException("Caminho de armazenamento inválido");
		}
		return destino;
	}

}
