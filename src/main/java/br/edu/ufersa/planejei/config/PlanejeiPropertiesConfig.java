package br.edu.ufersa.planejei.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Registro das propriedades de configuração do Planejei.
 */
@Configuration
@EnableConfigurationProperties({EmailProperties.class, TokenProperties.class})
public class PlanejeiPropertiesConfig {
}
