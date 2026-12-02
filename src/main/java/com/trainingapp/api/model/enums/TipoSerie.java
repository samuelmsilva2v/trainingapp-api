package com.trainingapp.api.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "NORMAL = série comum; DROP = etapa de drop-set, logo depois da série normal, sem descanso entre etapas. "
		+ "O bloco conta como uma série só.")
public enum TipoSerie {
	NORMAL, DROP
}
