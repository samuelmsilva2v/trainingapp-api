package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Token de um link enviado por e-mail")
public record TokenRequest(@NotBlank @Size(max = 200) String token) {
}
