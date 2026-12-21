package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "EXERCICIO")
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

	@Column(name = "IN_DISPONIVEL", nullable = false)
	private boolean disponivel = true;

	/** Demanda física, 1 a 3 estrelas: define o XP base da série (RegrasGamificacao.xpBase). */
	@Column(nullable = false)
	private int tier = 2;

	/** Até 2 grupos além do principal, do que mais trabalha ao que menos (api#53). Uma consulta carrega os da lista. */
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "GRUPO_SECUNDARIO", joinColumns = @JoinColumn(name = "EXERCICIO_ID"))
	@OrderColumn(name = "ORDEM")
	private List<GrupoSecundario> secundarios = new ArrayList<>();

	@ManyToOne(fetch = FetchType.LAZY)
	private Usuario usuario;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;

	public boolean isPesoCorporal() {
		return equipamento == Equipamento.PESO_CORPORAL;
	}
}
