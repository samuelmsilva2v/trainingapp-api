package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Login Google pelo fluxo de código em popup (web)")
public record GoogleRequest(
		@Schema(description = "Código de autorização devolvido pelo popup do Google")
		@NotBlank @Size(max = 2048) String codigo) {
}
