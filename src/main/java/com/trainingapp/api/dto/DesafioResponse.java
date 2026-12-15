package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Desafio da semana corrente e o progresso do usuário")
public record DesafioResponse(
		@Schema(description = "Identificador estável do desafio")
		String codigo,
		String nome,
		@Schema(description = "Dificuldade de 1 a 3; a semana tem um desafio de cada")
		int dificuldade,
		int progresso,
		int meta,
		@Schema(description = "Unidade do progresso e da meta (\"min\" ou \"t\"); nula quando é uma contagem")
		String unidade,
		@Schema(description = "XP creditado ao cumprir")
		int xp,
		boolean cumprido) {
}
