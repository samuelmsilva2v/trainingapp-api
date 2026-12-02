package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Uma faixa de conquista e o progresso do usuário nela")
public record ConquistaResponse(
		@Schema(description = "Identificador estável da conquista", example = "MADRUGADOR")
		String codigo,
		String nome,
		@Schema(description = "O que é preciso fazer")
		String descricao,
		boolean conquistada,
		@Schema(description = "Família de faixas a que pertence", example = "Constância")
		String familia,
		@Schema(description = "Posição da faixa dentro da família, a partir de 1")
		int faixa,
		@Schema(description = "Quanto o usuário já tem, na mesma unidade da meta")
		int progresso,
		int meta,
		@Schema(description = "Conquista secreta: o front esconde o nome e a descrição até ser conquistada")
		boolean oculta) {
}
