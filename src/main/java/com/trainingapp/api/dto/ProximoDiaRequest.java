package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Dia escolhido como próximo treino da rotação")
public record ProximoDiaRequest(
		@Schema(description = "Posição do dia na rotação, a partir de 0", example = "2")
		@NotNull Integer diaOrdem) {
}
