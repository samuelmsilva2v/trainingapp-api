package com.trainingapp.api.job;

import com.trainingapp.api.service.FilaEmailService;
import com.trainingapp.api.model.AnexoEmail;
import com.trainingapp.api.model.EmailPendente;
import com.trainingapp.api.repository.EmailPendenteRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EmailWorkerTest {

	@Autowired
	FilaEmailService fila;

	@Autowired
	EmailPendenteRepository repository;

	@Autowired
	Clock relogio;

	JavaMailSender smtp = mock(JavaMailSender.class);
	EmailWorker worker;

	@BeforeEach
	void criarWorker() {
		worker = new EmailWorker(repository, smtp, relogio, "TrainingApp <nao-responda@teste.com>");
	}

	private EmailPendente enfileirar(String corpo) {
		fila.enfileirar("maria@teste.com", "Assunto", corpo);
		EmailPendente email = repository.findAll().stream().filter(e -> e.getCorpo().equals(corpo)).findFirst().orElseThrow();
		email.setProximaTentativaEm(Instant.now(relogio).minusSeconds(1));
		return email;
	}

	@Test
	void enviaEApagaOCorpoComOLink() {
		EmailPendente email = enfileirar("link secreto");

		worker.enviarPendentes();

		verify(smtp).send(any(SimpleMailMessage.class));
		assertThat(email.getEnviadoEm()).isNotNull();
		assertThat(email.getCorpo()).isEmpty();

		worker.enviarPendentes();
		verify(smtp).send(any(SimpleMailMessage.class));
	}

	@Test
	void responderParaViraReplyTo() {
		fila.enfileirar("suporte@teste.com", "[Bug] travou", "relato", "maria@teste.com", List.of());
		EmailPendente email = repository.findAll().getFirst();
		email.setProximaTentativaEm(Instant.now(relogio).minusSeconds(1));
		ArgumentCaptor<SimpleMailMessage> enviada = ArgumentCaptor.forClass(SimpleMailMessage.class);

		worker.enviarPendentes();

		verify(smtp).send(enviada.capture());
		assertThat(enviada.getValue().getTo()).containsExactly("suporte@teste.com");
		assertThat(enviada.getValue().getReplyTo()).isEqualTo("maria@teste.com");
	}

	@Test
	void comImagensEnviaOsAnexosEOsApagaDepois() throws Exception {
		fila.enfileirar("suporte@teste.com", "[Bug] travou", "relato", "maria@teste.com",
				List.of(new AnexoEmail(new byte[] {1, 2}, "image/jpeg"), new AnexoEmail(new byte[] {3}, "image/png")));
		EmailPendente email = repository.findAll().getFirst();
		email.setProximaTentativaEm(Instant.now(relogio).minusSeconds(1));
		doThrow(new MailSendException("SMTP fora do ar")).when(smtp).send(any(MimeMessagePreparator.class));

		worker.enviarPendentes();
		assertThat(email.getAnexos()).hasSize(2);

		// Lê a mensagem no envio: depois dele os anexos somem da entidade.
		MimeMessage mime = new MimeMessage((Session) null);
		doAnswer(chamada -> {
			chamada.<MimeMessagePreparator>getArgument(0).prepare(mime);
			return null;
		}).when(smtp).send(any(MimeMessagePreparator.class));
		email.setProximaTentativaEm(Instant.now(relogio).minusSeconds(1));
		worker.enviarPendentes();

		MimeMultipart partes = (MimeMultipart) mime.getContent();
		assertThat(partes.getCount()).isEqualTo(3);
		assertThat(partes.getBodyPart(1).getFileName()).isEqualTo("imagem-1.jpeg");
		assertThat(partes.getBodyPart(2).getFileName()).isEqualTo("imagem-2.png");
		assertThat(mime.getSubject()).isEqualTo("[Bug] travou");
		assertThat(mime.getReplyTo()[0]).hasToString("maria@teste.com");
		assertThat(email.getEnviadoEm()).isNotNull();
		assertThat(email.getAnexos()).isEmpty();
	}

	@Test
	void falhaDeSmtpAgendaNovaTentativaComEsperaCrescenteEDesisteNaQuinta() {
		doThrow(new MailSendException("SMTP fora do ar")).when(smtp).send(any(SimpleMailMessage.class));
		EmailPendente email = enfileirar("link");

		worker.enviarPendentes();

		assertThat(email.getTentativas()).isEqualTo(1);
		assertThat(email.getEnviadoEm()).isNull();
		assertThat(email.getErro()).contains("SMTP fora do ar");
		assertThat(email.getProximaTentativaEm()).isAfter(Instant.now(relogio).plus(Duration.ofSeconds(30)));

		worker.enviarPendentes();
		assertThat(email.getTentativas()).isEqualTo(1);

		for (int i = 1; i < EmailWorker.MAX_TENTATIVAS; i++) {
			email.setProximaTentativaEm(Instant.now(relogio).minusSeconds(1));
			worker.enviarPendentes();
		}
		assertThat(email.getTentativas()).isEqualTo(EmailWorker.MAX_TENTATIVAS);
		email.setProximaTentativaEm(Instant.now(relogio).minusSeconds(1));
		worker.enviarPendentes();
		assertThat(email.getTentativas()).isEqualTo(EmailWorker.MAX_TENTATIVAS);
		assertThat(email.getCorpo()).isEqualTo("link");
	}

	@Test
	void semNadaPendenteNaoEnvia() {
		worker.enviarPendentes();
		verify(smtp, never()).send(any(SimpleMailMessage.class));
	}
}
