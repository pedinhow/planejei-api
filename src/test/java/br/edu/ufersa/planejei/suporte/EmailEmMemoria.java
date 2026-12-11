package br.edu.ufersa.planejei.suporte;

import br.edu.ufersa.planejei.common.exception.FalhaEnvioEmailException;
import br.edu.ufersa.planejei.notificacao.EnvioEmail;

import java.util.ArrayList;
import java.util.List;

/**
 * Envio de e-mail em memória para testes: nenhuma mensagem sai do processo e
 * nenhuma credencial do Mailtrap é necessária.
 */
public class EmailEmMemoria implements EnvioEmail {

	private final List<Mensagem> mensagens = new ArrayList<>();
	private boolean falhar;

	@Override
	public void enviar(String destinatario, String assunto, String corpo) {
		if (falhar) {
			throw new FalhaEnvioEmailException("Falha simulada no envio");
		}
		mensagens.add(new Mensagem(destinatario, assunto, corpo));
	}

	public void limpar() {
		mensagens.clear();
		falhar = false;
	}

	public void falharProximosEnvios(boolean falhar) {
		this.falhar = falhar;
	}

	public List<Mensagem> mensagens() {
		return List.copyOf(mensagens);
	}

	public record Mensagem(String destinatario, String assunto, String corpo) {
	}

}
