package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Confirmação para excluir a conta: a senha ou um novo login Google (código do popup ou ID token)")
public record ExcluirContaRequest(
		@Schema(description = "Senha atual, para conta com senha")
		@Size(max = 72) String senha,
		@Schema(description = "Código do popup do Google (web)")
		@Size(max = 2048) String codigo,
		@Schema(description = "ID token do Google (app Android)")
		@Size(max = 4096) String idToken) {
}
