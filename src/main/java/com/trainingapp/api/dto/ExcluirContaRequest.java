package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Confirmação para excluir a conta: a senha ou um novo login Google (ID token do Credential Manager)")
public record ExcluirContaRequest(
		@Schema(description = "Senha atual, para conta com senha")
		@Size(max = 72) String senha,
		@Schema(description = "ID token do Google")
		@Size(max = 4096) String idToken) {
}
