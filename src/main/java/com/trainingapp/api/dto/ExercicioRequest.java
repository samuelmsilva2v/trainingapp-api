package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Exercício próprio do usuário, fora do catálogo")
public record ExercicioRequest(
		@NotBlank @Size(max = 150) String nome,
		@NotNull GrupoMuscular grupoMuscular,
		@NotNull Equipamento equipamento) {
}
