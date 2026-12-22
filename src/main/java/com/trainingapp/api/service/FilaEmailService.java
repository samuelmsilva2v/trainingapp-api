package com.trainingapp.api.service;

import com.trainingapp.api.model.AnexoEmail;
import com.trainingapp.api.model.EmailPendente;
import com.trainingapp.api.repository.EmailPendenteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class FilaEmailService {

	private final EmailPendenteRepository repository;
	private final Clock relogio;

	public FilaEmailService(EmailPendenteRepository repository, Clock relogio) {
		this.repository = repository;
		this.relogio = relogio;
	}

	@Transactional
	public void enfileirar(String destinatario, String assunto, String corpo) {
		enfileirar(destinatario, assunto, corpo, null, List.of());
	}

	@Transactional
	public void enfileirar(String destinatario, String assunto, String corpo, String responderPara, List<AnexoEmail> anexos) {
		EmailPendente email = new EmailPendente();
		email.setDestinatario(destinatario);
		email.setResponderPara(responderPara);
		email.setAssunto(assunto);
		email.setCorpo(corpo);
		email.getAnexos().addAll(anexos);
		email.setProximaTentativaEm(Instant.now(relogio));
		repository.save(email);
	}
}
