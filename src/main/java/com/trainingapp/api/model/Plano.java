package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.Objetivo;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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
@Table(name = "PLANO")
@Getter
@Setter
@NoArgsConstructor
public class Plano {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Usuario usuario;

	@Column(nullable = false, length = 100)
	private String nome;

	@Enumerated(EnumType.STRING)
	/** Opcional (V13): nulo quando a pessoa não escolheu um objetivo. */
	@Column(length = 30)
	private Objetivo objetivo;

	@Column(name = "IN_ATIVO", nullable = false)
	private boolean ativo;

	@Column(nullable = false, columnDefinition = "integer default 0 not null")
	private int posicaoProximoDia;

	@OneToMany(mappedBy = "plano", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("ordem")
	private List<DiaTreino> dias = new ArrayList<>();

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;

	public int indiceProximoDia() {
		return dias.isEmpty() ? 0 : posicaoProximoDia % dias.size();
	}

	public void irPara(int diaOrdem) {
		posicaoProximoDia = diaOrdem;
	}

	public void avancarApos(int diaOrdem) {
		posicaoProximoDia = dias.isEmpty() ? 0 : (diaOrdem + 1) % dias.size();
	}
}
