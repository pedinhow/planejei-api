package br.edu.ufersa.planejei.config;

import br.edu.ufersa.planejei.armazenamento.ArmazenamentoArquivos;
import br.edu.ufersa.planejei.armazenamento.ArmazenamentoDiscoLocal;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Escolhe a implementação de armazenamento de materiais.
 *
 * <p>A API depende da interface {@link ArmazenamentoArquivos}. Trocar disco
 * local por S3/MinIO no futuro significa apenas registrar outro bean, sem
 * alterar serviço, controller ou banco.</p>
 */
@Configuration
@EnableConfigurationProperties(UploadProperties.class)
public class UploadConfig {

	@Bean
	public ArmazenamentoArquivos armazenamentoArquivos(UploadProperties propriedades) {
		return new ArmazenamentoDiscoLocal(propriedades.diretorio());
	}

}
