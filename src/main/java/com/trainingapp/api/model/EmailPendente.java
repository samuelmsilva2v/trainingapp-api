package com.trainingapp.api.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "EMAIL_PENDENTE")
@Getter
@Setter
@NoArgsConstructor
public class EmailPendente {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false)
	private String destinatario;

	@Column(nullable = false, length = 200)
	private String assunto;

	@Column(nullable = false, length = 4000)
	private String corpo;

	@Column(nullable = false)
	private int tentativas;

	@Column(nullable = false)
	private Instant proximaTentativaEm;

	private Instant enviadoEm;

	@Column(length = 500)
	private String erro;

	private String responderPara;

	/** EAGER porque o worker lê e apaga os anexos fora de transação. */
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "ANEXO_EMAIL", joinColumns = @JoinColumn(name = "EMAIL_PENDENTE_ID"))
	@OrderColumn(name = "ORDEM")
	private List<AnexoEmail> anexos = new ArrayList<>();

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;
}
