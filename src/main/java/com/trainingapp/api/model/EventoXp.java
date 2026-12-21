package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.TipoXp;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "EVENTO_XP", uniqueConstraints = { @UniqueConstraint(columnNames = { "USUARIO_ID", "DIA_UNICO" }),
		@UniqueConstraint(columnNames = { "USUARIO_ID", "CODIGO" }) })
@Getter
@Setter
@NoArgsConstructor
public class EventoXp {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Usuario usuario;

	@Column(nullable = false)
	private UUID sessaoId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TipoXp tipo;

	@Column(nullable = false)
	private int pontos;

	private UUID exercicioId;

	@Column(nullable = false)
	private LocalDate dia;

	// Só no evento SERIES: a chave única garante um treino válido por usuário por dia.
	@Column(name = "DIA_UNICO")
	private LocalDate diaUnico;

	@Column(length = 60)
	private String codigo;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;
}
