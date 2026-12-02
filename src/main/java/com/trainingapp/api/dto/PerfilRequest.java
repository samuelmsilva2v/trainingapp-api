package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

@Schema(description = "Dados editáveis do perfil")
public record PerfilRequest(@NotBlank @Size(max = 100) String nome,
		@Schema(description = "A cada quantos dias lembrar de registrar o peso: 7, 15 ou 30; vazio = sem lembrete",
				allowableValues = {"7", "15", "30"})
		Integer lembretePesoDias) {

	@AssertTrue(message = "lembretePesoDias deve ser 7, 15 ou 30")
	boolean isLembreteValido() {
		return lembretePesoDias == null || Set.of(7, 15, 30).contains(lembretePesoDias);
	}
}
