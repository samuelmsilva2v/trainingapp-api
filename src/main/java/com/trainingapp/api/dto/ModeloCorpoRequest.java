package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.ModeloCorpo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Desenho do mapa do corpo escolhido pelo usuário")
public record ModeloCorpoRequest(
		@NotNull ModeloCorpo modeloCorpo) {
}
