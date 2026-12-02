package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "O que o usuário tem para treinar hoje")
public record HojeResponse(
		@Schema(description = "Plano ativo; nulo sem plano ativo")
		UUID planoId,
		@Schema(description = "Nome do plano ativo; nulo sem plano ativo")
		String planoNome,
		@Schema(description = "Dias na rotação do plano ativo; 0 sem plano ativo")
		int totalDias,
		@Schema(description = "Próximo dia da rotação; nulo sem plano ativo ou se o plano não tem dias")
		PlanoResponse.DiaResponse proximoDia,
		@Schema(description = "Sessão em andamento, se houver; independe do plano ativo")
		SessaoResponse sessaoEmAndamento) {
}
