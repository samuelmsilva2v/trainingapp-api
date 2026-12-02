package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Configuração pública da tela de login e versão do build em execução")
public record AuthConfigResponse(
		@Schema(description = "Client id OAuth do Google; vazio quando o login Google está desligado")
		String googleClientId,
		@Schema(description = "Versão do build: <sha da API>-<sha do front>-<execução da esteira>; \"dev\" fora da esteira",
				example = "68bbc0b-3f2a9c1-19876543210")
		String versao) {
}
