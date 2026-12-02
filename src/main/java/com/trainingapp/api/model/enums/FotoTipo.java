package com.trainingapp.api.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Foto exibida no perfil: PADRAO = avatar com as iniciais, GOOGLE = foto da conta Google (fotoGoogleUrl), "
		+ "PROPRIA = enviada pelo usuário (GET /api/perfil/foto)")
public enum FotoTipo {
	PADRAO, GOOGLE, PROPRIA
}
