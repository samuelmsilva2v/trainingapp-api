package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exercicio")
@Getter
@Setter
@NoArgsConstructor
public class Exercicio {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(unique = true)
	private String slug;

	@Column(nullable = false, length = 150)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private GrupoMuscular grupoMuscular;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Equipamento equipamento;

	@Column(nullable = false)
	private boolean disponivel = true;

	/** Demanda fisica, 1 a 3 estrelas: define o XP base da serie (Regras.xpBase). */
	@Column(nullable = false)
	private int tier = 2;

	@ManyToOne(fetch = FetchType.LAZY)
	private Usuario usuario;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;

	public boolean isPesoCorporal() {
		return equipamento == Equipamento.PESO_CORPORAL;
	}
}
