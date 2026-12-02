package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.model.enums.Objetivo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Prévia de um plano recebido por link; é uma cópia, sem carga alvo")
public record PlanoCompartilhadoResponse(String nome, Objetivo objetivo,
		@Schema(description = "Primeiro nome do perfil de quem gerou o link; nulo se o perfil não tem nome")
		String compartilhadoPor,
		@Schema(description = "Quem abriu é o próprio dono do link")
		boolean seu,
		List<DiaResponse> dias) {

	@Schema(name = "PlanoCompartilhadoDiaResponse", description = "Dia de treino da prévia")
	public record DiaResponse(String nome, List<ItemResponse> exercicios) {
	}

	@Schema(name = "PlanoCompartilhadoItemResponse", description = "Exercício da prévia com a meta de cada série")
	public record ItemResponse(
			String exercicioNome,
			GrupoMuscular grupoMuscular,
			Equipamento equipamento,
			@Schema(description = "URLs das fotos de posição inicial e final; vazia para exercício próprio")
			List<String> imagens,
			int series,
			int repsMin,
			int repsMax,
			@Schema(description = "Descanso entre séries, em segundos")
			Integer descansoSegundos,
			@Schema(description = "Etapas de drop-set além da primeira, em cada série; 0 = séries normais")
			int drops) {
	}

	@Schema(name = "PlanoCompartilhadoLinkResponse", description = "Link de compartilhamento gerado")
	public record LinkResponse(
			@Schema(description = "Endereço completo da prévia na web", example = "https://apptraining.duckdns.org/compartilhado/abcdEFGH12345678")
			String link) {
	}
}
