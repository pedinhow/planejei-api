package br.edu.ufersa.planejei.suporte;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Substitui o envio SMTP por uma implementação em memória nos testes.
 * O bean é @Primary, então os serviços injetam esta implementação.
 */
@TestConfiguration
public class EmailDeTesteConfig {

	@Bean
	@Primary
	public EmailEmMemoria emailEmMemoria() {
		return new EmailEmMemoria();
	}

}
