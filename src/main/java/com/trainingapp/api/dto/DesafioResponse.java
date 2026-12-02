package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Desafio da semana corrente e o progresso do usuário")
public record DesafioResponse(
		@Schema(description = "Identificador estável do desafio")
		String codigo,
		String nome,
		int progresso,
		int meta,
		@Schema(description = "XP creditado ao cumprir")
		int xp,
		boolean cumprido) {
}
