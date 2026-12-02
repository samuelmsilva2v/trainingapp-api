package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Configuração pública da tela de login")
public record AuthConfigResponse(
		@Schema(description = "Client id OAuth do Google; vazio quando o login Google está desligado")
		String googleClientId) {
}
