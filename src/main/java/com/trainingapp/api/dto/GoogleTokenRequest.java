package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Login Google por ID token (app Android, via Credential Manager)")
public record GoogleTokenRequest(
		@Schema(description = "ID token JWT emitido pelo Google")
		@NotBlank @Size(max = 4096) String idToken) {
}
