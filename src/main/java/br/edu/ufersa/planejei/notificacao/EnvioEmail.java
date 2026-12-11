package br.edu.ufersa.planejei.notificacao;

/**
 * Porta de envio de e-mails do Planejei.
 *
 * <p>Os serviços de recuperação e de confirmação dependem apenas desta
 * interface, sem conhecer Mailtrap, SMTP ou credenciais. Assim o provedor pode
 * ser substituído sem tocar nas regras de negócio.</p>
 */
public interface EnvioEmail {

	void enviar(String destinatario, String assunto, String corpo);

}
