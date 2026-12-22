package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Tema escolhido pelo usuário")
public record TemaRequest(
		@Schema(description = "escuro ou claro", example = "escuro")
		@NotNull @Pattern(regexp = "escuro|claro") String tema) {
}
