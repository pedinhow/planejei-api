package br.edu.ufersa.planejei.auditoria.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Descobre o IP de origem da requisição atual.
 *
 * <p>Usa {@code getRemoteAddr()}, que é o endereço da conexão TCP. Cabeçalhos
 * como {@code X-Forwarded-For} não são confiados porque o cliente pode
 * falsificá-los; atrás de um proxy conhecido, a configuração de IP real deve
 * ser feita no servidor de borda.</p>
 *
 * <p>Fora de uma requisição HTTP (testes de serviço, tarefas internas) devolve
 * {@code null}, e o log fica sem IP.</p>
 */
@Component
public class IpCliente {

	public String obter() {
		RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
		if (atributos instanceof ServletRequestAttributes servlet) {
			HttpServletRequest request = servlet.getRequest();
			return request.getRemoteAddr();
		}
		return null;
	}

}
