package com.trainingapp.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tokens de acesso devolvidos pelo login e pelo refresh")
public record AcessoResponse(
		@Schema(description = "Access token JWT; vai no header Authorization: Bearer")
		String acesso,
		@Schema(description = "Validade do access token, em segundos", example = "900")
		long expiraEmSegundos,
		@Schema(description = "Refresh token; só vem para o app Android (X-Cliente: android), a web o recebe no cookie")
		@JsonInclude(JsonInclude.Include.NON_NULL) String refresh) {

	public AcessoResponse(String acesso, long expiraEmSegundos) {
		this(acesso, expiraEmSegundos, null);
	}

	public AcessoResponse comRefresh(String refresh) {
		return new AcessoResponse(acesso, expiraEmSegundos, refresh);
	}
}
