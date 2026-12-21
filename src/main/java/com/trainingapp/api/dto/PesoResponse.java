package com.trainingapp.api.dto;

import com.trainingapp.api.model.RegistroPeso;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Pesagem de um dia")
public record PesoResponse(LocalDate data,
		@Schema(description = "Peso corporal em kg", example = "78.4")
		BigDecimal pesoKg) {

	public static PesoResponse de(RegistroPeso registro) {
		return new PesoResponse(registro.getData(), registro.getPesoKg());
	}
}
