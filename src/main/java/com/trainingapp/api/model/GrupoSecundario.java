package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.GrupoMuscular;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Grupo que o exercício também trabalha, com o peso da série para a maestria (0.50 ou 0.25). */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class GrupoSecundario {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private GrupoMuscular grupo;

	@Column(nullable = false, precision = 3, scale = 2)
	private BigDecimal fator;
}
