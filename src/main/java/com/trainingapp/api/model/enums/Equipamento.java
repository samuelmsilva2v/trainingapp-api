package com.trainingapp.api.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Equipamento do exercício; em PESO_CORPORAL a carga é ignorada e o recorde é por repetições")
public enum Equipamento {
	BARRA, HALTERES, MAQUINA, CABO, PESO_CORPORAL, KETTLEBELL, ELASTICO, OUTRO
}
