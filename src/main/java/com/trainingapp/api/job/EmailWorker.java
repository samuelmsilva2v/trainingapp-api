package com.trainingapp.api.job;

import com.trainingapp.api.model.AnexoEmail;
import com.trainingapp.api.model.EmailPendente;
import com.trainingapp.api.repository.EmailPendenteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMailMessage;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

// shortcut: assume uma única instância da API; com várias, dois workers poderiam enviar o mesmo e-mail (usar SKIP LOCKED).
@Component
@ConditionalOnProperty("spring.mail.host")
public class EmailWorker {

	static final int MAX_TENTATIVAS = 5;

	private static final Logger log = LoggerFactory.getLogger(EmailWorker.class);

	private final EmailPendenteRepository repository;
	private final JavaMailSender mailSender;
	private final Clock relogio;
	private final String remetente;

	public EmailWorker(EmailPendenteRepository repository, JavaMailSender mailSender, Clock relogio,
			@Value("${trainingapp.email.remetente}") String remetente) {
		this.repository = repository;
		this.mailSender = mailSender;
		this.relogio = relogio;
		this.remetente = remetente;
	}

	@Scheduled(fixedDelayString = "${trainingapp.email.intervalo-ms:5000}")
	public void enviarPendentes() {
		List<EmailPendente> pendentes = repository
				.findTop20ByEnviadoEmIsNullAndTentativasLessThanAndProximaTentativaEmLessThanEqualOrderByCriadoEmAsc(
						MAX_TENTATIVAS, Instant.now(relogio));
		for (EmailPendente email : pendentes) {
			try {
				enviar(email);
				email.setEnviadoEm(Instant.now(relogio));
				email.setCorpo("");
				email.getAnexos().clear();
				email.setErro(null);
			}
			catch (RuntimeException e) {
				email.setTentativas(email.getTentativas() + 1);
				email.setProximaTentativaEm(Instant.now(relogio).plus(Duration.ofMinutes(1L << (email.getTentativas() - 1))));
				String erro = String.valueOf(e.getMessage());
				email.setErro(erro.substring(0, Math.min(erro.length(), 500)));
				log.warn("Falha ao enviar e-mail {} (tentativa {}): {}", email.getId(), email.getTentativas(), e.toString());
			}
			repository.save(email);
		}
	}

	private void enviar(EmailPendente email) {
		SimpleMailMessage mensagem = new SimpleMailMessage();
		mensagem.setFrom(remetente);
		mensagem.setTo(email.getDestinatario());
		if (email.getResponderPara() != null) {
			mensagem.setReplyTo(email.getResponderPara());
		}
		mensagem.setSubject(email.getAssunto());
		mensagem.setText(email.getCorpo());
		if (email.getAnexos().isEmpty()) {
			mailSender.send(mensagem);
			return;
		}
		mailSender.send(mime -> {
			MimeMessageHelper comAnexos = new MimeMessageHelper(mime, true, "UTF-8");
			mensagem.copyTo(new MimeMailMessage(comAnexos));
			int numero = 1;
			for (AnexoEmail anexo : email.getAnexos()) {
				String extensao = anexo.getContentType().substring("image/".length());
				comAnexos.addAttachment("imagem-" + numero++ + "." + extensao, new ByteArrayResource(anexo.getBytes()),
						anexo.getContentType());
			}
		});
	}
}
