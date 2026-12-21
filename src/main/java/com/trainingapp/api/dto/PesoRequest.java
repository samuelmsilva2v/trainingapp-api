package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "Pesagem do dia")
public record PesoRequest(
		@Schema(description = "Peso corporal em kg", example = "78.4")
		@NotNull @DecimalMin("20") @DecimalMax("400") @Digits(integer = 3, fraction = 2) BigDecimal pesoKg) {
}
