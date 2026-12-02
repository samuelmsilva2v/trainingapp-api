package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Login com e-mail e senha")
public record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank String senha) {
}
