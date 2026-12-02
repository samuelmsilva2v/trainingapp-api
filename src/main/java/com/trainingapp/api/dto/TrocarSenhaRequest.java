package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Troca de senha de um usuário logado")
public record TrocarSenhaRequest(@NotBlank String senhaAtual,
		@Schema(description = "8+ caracteres com maiúscula, minúscula, número e símbolo")
		@NotBlank @Size(max = 72) String novaSenha,
		@Schema(description = "Refresh token deste aparelho (app Android), para mantê-lo conectado; a web usa o cookie")
		@Size(max = 200) String refresh) {
}
