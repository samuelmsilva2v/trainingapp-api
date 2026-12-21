package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.TipoSerie;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "SERIE_SESSAO")
@Getter
@Setter
@NoArgsConstructor
public class SerieSessao {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private ExercicioSessao exercicioSessao;

	@Column(nullable = false)
	private int ordem;

	private Integer reps;

	@Column(precision = 6, scale = 2)
	private BigDecimal carga;

	@Column(name = "IN_CONCLUIDA", nullable = false)
	private boolean concluida;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TipoSerie tipo = TipoSerie.NORMAL;
}
