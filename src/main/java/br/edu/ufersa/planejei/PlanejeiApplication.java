package br.edu.ufersa.planejei;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do backend do Planejei.
 *
 * <p>A anotação {@code @SpringBootApplication} reúne três configurações:
 * {@code @Configuration}, {@code @EnableAutoConfiguration} e {@code @ComponentScan}.
 * O componente scan parte deste pacote ({@code br.edu.ufersa.planejei}), por isso todos
 * os módulos do sistema devem ficar abaixo dele.</p>
 */
@SpringBootApplication
@EnableScheduling
public class PlanejeiApplication {

	public static void main(String[] args) {
		SpringApplication.run(PlanejeiApplication.class, args);
	}

}
