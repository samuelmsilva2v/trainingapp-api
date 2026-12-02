package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Tema escolhido pelo usuário")
public record TemaRequest(
		@Schema(description = "Código do tema; os temas além de escuro e claro são liberados pelo nível", example = "escuro")
		@NotBlank String tema) {
}
