package com.trainingapp.api.dto;


import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.model.enums.Objetivo;
import com.trainingapp.api.model.Plano;
import com.trainingapp.api.service.ImagemExercicioService;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Plano completo, com dias e exercícios")
public record PlanoResponse(
		UUID id,
		String nome,
		Objetivo objetivo,
		@Schema(description = "É o plano em uso; só um fica ativo por vez")
		boolean ativo,
		@Schema(description = "Dias na ordem da rotação")
		List<DiaResponse> dias) {

	@Schema(description = "Dia de treino do plano")
	public record DiaResponse(UUID id, String nome,
			@Schema(description = "Posição na rotação, a partir de 0")
			int ordem,
			@Schema(description = "Exercícios na ordem de execução")
			List<ItemResponse> exercicios) {
	}

	@Schema(description = "Exercício de um dia do plano, com a meta de cada série")
	public record ItemResponse(
			UUID id,
			UUID exercicioId,
			String exercicioNome,
			GrupoMuscular grupoMuscular,
			@Schema(description = "Até 2 grupos que o exercício também trabalha, do que mais trabalha ao que menos")
			List<SecundarioResponse> secundarios,
			Equipamento equipamento,
			@Schema(description = "URLs das fotos de posição inicial e final; vazia para exercício próprio")
			List<String> imagens,
			@Schema(description = "Demanda física de 1 a 3 estrelas; define o XP base de cada série", minimum = "1", maximum = "3")
			int tier,
			@Schema(description = "Posição no dia, a partir de 0")
			int ordem,
			int series,
			int repsMin,
			int repsMax,
			@Schema(description = "Carga alvo em kg; nula = sem alvo", example = "62.5")
			BigDecimal cargaAlvo,
			@Schema(description = "Descanso entre séries, em segundos")
			Integer descansoSegundos,
			@Schema(description = "Etapas de drop-set além da primeira, em cada série; 0 = séries normais")
			int drops) {
	}

	public static PlanoResponse de(Plano plano, ImagemExercicioService imagens) {
		List<DiaResponse> dias = plano.getDias().stream()
				.map(dia -> new DiaResponse(dia.getId(), dia.getNome(), dia.getOrdem(),
						dia.getExercicios().stream()
								.map(i -> new ItemResponse(i.getId(), i.getExercicio().getId(),
										i.getExercicio().getNome(), i.getExercicio().getGrupoMuscular(), SecundarioResponse.de(i.getExercicio().getSecundarios()),
										i.getExercicio().getEquipamento(), imagens.urls(i.getExercicio()), i.getExercicio().getTier(), i.getOrdem(), i.getSeries(),
										i.getRepsMin(), i.getRepsMax(), i.getCargaAlvo(), i.getDescansoSegundos(), i.getDrops()))
								.toList()))
				.toList();
		return new PlanoResponse(plano.getId(), plano.getNome(), plano.getObjetivo(), plano.isAtivo(), dias);
	}
}
