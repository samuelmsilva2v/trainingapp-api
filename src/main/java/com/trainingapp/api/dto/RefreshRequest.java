package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Refresh token no corpo (o app guarda o seu no Keystore do Android)")
public record RefreshRequest(
		@Schema(description = "Refresh token opaco recebido no login")
		@Size(max = 200) String refresh) {
}
