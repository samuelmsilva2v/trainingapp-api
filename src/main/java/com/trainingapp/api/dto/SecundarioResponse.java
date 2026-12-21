package com.trainingapp.api.dto;

import com.trainingapp.api.model.GrupoSecundario;
import com.trainingapp.api.model.enums.GrupoMuscular;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Grupo que o exercício também trabalha (sinergista), com o peso da série para a maestria")
public record SecundarioResponse(
		GrupoMuscular grupo,
		@Schema(description = "0.5 = ajuda muito; 0.25 = ajuda pouco", example = "0.5")
		double fator) {

	public static List<SecundarioResponse> de(List<GrupoSecundario> secundarios) {
		return secundarios.stream().map(s -> new SecundarioResponse(s.getGrupo(), s.getFator().doubleValue())).toList();
	}
}
