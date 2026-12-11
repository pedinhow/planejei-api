package br.edu.ufersa.planejei.notificacao;

import br.edu.ufersa.planejei.common.exception.FalhaEnvioEmailException;
import br.edu.ufersa.planejei.config.EmailProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envio por SMTP. A configuração padrão aponta para o Mailtrap Sandbox;
 * para envio real basta trocar as variáveis de ambiente, sem mudar código.
 */
@Service
public class SmtpEmailService implements EnvioEmail {

	private static final Logger log = LoggerFactory.getLogger(SmtpEmailService.class);

	private final JavaMailSender mailSender;
	private final EmailProperties properties;

	public SmtpEmailService(JavaMailSender mailSender, EmailProperties properties) {
		this.mailSender = mailSender;
		this.properties = properties;
	}

	@Override
	public void enviar(String destinatario, String assunto, String corpo) {
		SimpleMailMessage mensagem = new SimpleMailMessage();
		mensagem.setFrom(properties.remetente());
		mensagem.setTo(destinatario);
		mensagem.setSubject(assunto);
		mensagem.setText(corpo);
		try {
			mailSender.send(mensagem);
		} catch (MailException ex) {
			// Nunca registra tokens ou conteúdo do e-mail, apenas o destinatário
			// normalizado e a causa para diagnóstico.
			log.warn("Falha ao enviar e-mail para {}", destinatario, ex);
			throw new FalhaEnvioEmailException(
					"Não foi possível enviar o e-mail. Tente novamente mais tarde.");
		}
	}

}
