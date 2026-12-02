package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Nova senha definida pelo link de redefinição")
public record RedefinirSenhaRequest(
		@Schema(description = "Token do link enviado por e-mail; vale 1 hora e um uso")
		@NotBlank @Size(max = 200) String token,
		@Schema(description = "8+ caracteres com maiúscula, minúscula, número e símbolo")
		@NotBlank @Size(max = 72) String senha) {
}
