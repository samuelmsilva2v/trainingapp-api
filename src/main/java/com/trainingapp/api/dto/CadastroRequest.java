package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Cadastro com e-mail e senha")
public record CadastroRequest(@NotBlank @Size(max = 100) String nome, @NotBlank @Email @Size(max = 254) String email,
		@Schema(description = "8+ caracteres com maiúscula, minúscula, número e símbolo")
		@NotBlank @Size(max = 72) String senha) {
}
