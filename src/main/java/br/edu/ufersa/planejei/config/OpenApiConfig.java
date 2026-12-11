package br.edu.ufersa.planejei.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração da documentação OpenAPI.
 *
 * <p>Como o frontend não faz parte do escopo deste TCC, o contrato da API é um
 * entregável: ele descreve, para quem for consumir o backend depois, todos os
 * recursos, payloads e códigos de resposta.</p>
 */
@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI planejeiOpenAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("Planejei API")
						.description("""
								API REST do backend do Planejei, aplicação de apoio ao planejamento
								pedagógico docente na Educação Básica.

								O catálogo BNCC cobre Língua Portuguesa e o Complemento de
								Computação do Ensino Fundamental (1º ao 9º ano), conforme a
								Resolução CNE/CEB nº 1/2022. As habilidades são organizadas por
								ano, campo de atuação e prática de linguagem.
								""")
						.version("0.1.0")
						.contact(new Contact()
								.name("Pedro Henrique Teixeira Torres"))
						.license(new License()
								.name("Uso acadêmico")));
	}

}
