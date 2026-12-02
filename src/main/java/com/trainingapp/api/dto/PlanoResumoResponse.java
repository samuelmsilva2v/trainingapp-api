package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Objetivo;
import com.trainingapp.api.model.Plano;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Plano na lista, sem os dias")
public record PlanoResumoResponse(UUID id, String nome, Objetivo objetivo,
		@Schema(description = "É o plano em uso; só um fica ativo por vez")
		boolean ativo,
		@Schema(description = "Dias de treino na rotação")
		int quantidadeDias) {

	public static PlanoResumoResponse de(Plano plano) {
		return new PlanoResumoResponse(plano.getId(), plano.getNome(), plano.getObjetivo(), plano.isAtivo(),
				plano.getDias().size());
	}
}
