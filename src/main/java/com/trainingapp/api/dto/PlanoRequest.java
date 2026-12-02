package com.trainingapp.api.dto;

import com.trainingapp.api.service.Blocos;
import com.trainingapp.api.model.enums.Objetivo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Plano inteiro, enviado ao criar e ao substituir")
public record PlanoRequest(
		@NotBlank @Size(max = 100) String nome,
		Objetivo objetivo,
		@Schema(description = "Dias de treino; a ordem da lista é a ordem da rotação (A, B, C...)")
		@NotEmpty @Size(max = 14) @Valid List<DiaRequest> dias) {

	@Schema(description = "Dia de treino do plano")
	public record DiaRequest(
			@Schema(example = "Treino A")
			@NotBlank @Size(max = 100) String nome,
			@Schema(description = "Exercícios na ordem de execução")
			@NotNull @Size(max = 30) @Valid List<ItemRequest> exercicios) {
	}

	@Schema(description = "Exercício de um dia do plano, com a meta de cada série")
	public record ItemRequest(
			@Schema(description = "Exercício do catálogo ou próprio do usuário")
			@NotNull UUID exercicioId,
			@Min(1) @Max(20) int series,
			@Schema(description = "Reps mínimas da faixa alvo; não pode passar de repsMax")
			@Min(1) @Max(100) int repsMin,
			@Min(1) @Max(100) int repsMax,
			@Schema(description = "Carga alvo em kg; vazia = sem alvo", example = "62.5")
			@DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal cargaAlvo,
			@Schema(description = "Descanso entre séries, em segundos", example = "90")
			@Min(0) @Max(1800) Integer descansoSegundos,
			@Schema(description = "Etapas de drop-set além da primeira, em cada série; 0 ou vazio = séries normais")
			@Min(0) @Max(Blocos.MAX_DROPS) Integer drops) {
	}
}
