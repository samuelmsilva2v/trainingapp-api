package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Genero;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Gênero informado pelo usuário")
public record GeneroRequest(
		@NotNull Genero genero) {
}
