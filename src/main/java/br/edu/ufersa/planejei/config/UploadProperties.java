package br.edu.ufersa.planejei.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Configuração do armazenamento de materiais.
 *
 * <p>{@code diretorio} é a raiz onde os arquivos são gravados. O valor é
 * relativo ao diretório de execução por padrão e pode ser trocado pela variável
 * de ambiente {@code UPLOAD_DIR}, sem alterar código.</p>
 */
@ConfigurationProperties(prefix = "planejei.upload")
public record UploadProperties(String diretorio, DataSize tamanhoMaximo) {

	public UploadProperties {
		if (diretorio == null || diretorio.isBlank()) {
			diretorio = "./dados/uploads";
		}
		if (tamanhoMaximo == null) {
			tamanhoMaximo = DataSize.ofMegabytes(10);
		}
	}

}
