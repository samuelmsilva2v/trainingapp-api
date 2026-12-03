package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Exercício próprio do usuário, fora do catálogo")
public record ExercicioRequest(
		@NotBlank @Size(max = 150) String nome,
		@NotNull GrupoMuscular grupoMuscular,
		@NotNull Equipamento equipamento,
		@Schema(description = "Até 2 grupos que ele também trabalha, além do principal; cada série vale 0,5 para eles")
		@Size(max = 2) List<@NotNull GrupoMuscular> secundarios) {

	public ExercicioRequest(String nome, GrupoMuscular grupoMuscular, Equipamento equipamento) {
		this(nome, grupoMuscular, equipamento, null);
	}
}
