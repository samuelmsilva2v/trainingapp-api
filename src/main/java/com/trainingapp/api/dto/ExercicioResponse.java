package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.service.ImagemExercicioService;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "Exercício do catálogo ou próprio do usuário")
public record ExercicioResponse(
		UUID id,
		String nome,
		GrupoMuscular grupoMuscular,
		@Schema(description = "Até 2 grupos que o exercício também trabalha, do que mais trabalha ao que menos")
		List<SecundarioResponse> secundarios,
		Equipamento equipamento,
		@Schema(description = "Exercício próprio do usuário, fora do catálogo")
		boolean personalizado,
		@Schema(description = "URLs das fotos de posição inicial e final; vazia para exercício próprio")
		List<String> imagens,
		@Schema(description = "Demanda física de 1 a 3 estrelas; define o XP base de cada série (6, 9 ou 12)", minimum = "1", maximum = "3")
		int tier) {

	public static ExercicioResponse de(Exercicio e, ImagemExercicioService imagens) {
		return new ExercicioResponse(e.getId(), e.getNome(), e.getGrupoMuscular(), SecundarioResponse.de(e.getSecundarios()), e.getEquipamento(),
				e.getUsuario() != null, imagens.urls(e), e.getTier());
	}
}
