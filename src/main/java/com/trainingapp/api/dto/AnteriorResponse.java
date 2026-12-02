package com.trainingapp.api.dto;

import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.enums.TipoSerie;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Última vez em que o exercício foi feito num treino concluído; serve de valor inicial das séries")
public record AnteriorResponse(UUID exercicioId,
		@Schema(description = "Sessão de onde vieram as séries")
		UUID sessaoId,
		@Schema(description = "Início dessa sessão")
		Instant iniciadaEm,
		@Schema(description = "Só as séries concluídas, na ordem")
		List<SerieAnterior> series) {

	@Schema(description = "Série concluída do último treino do exercício")
	public record SerieAnterior(
			@Schema(description = "Posição da série no exercício, a partir de 0")
			int ordem,
			Integer reps,
			@Schema(description = "Carga em kg; nula em exercício de peso corporal")
			BigDecimal carga,
			TipoSerie tipo) {
	}

	public static AnteriorResponse de(ExercicioSessao e) {
		return new AnteriorResponse(e.getExercicio().getId(), e.getSessao().getId(), e.getSessao().getIniciadaEm(),
				e.getSeries().stream()
						.filter(s -> s.isConcluida())
						.map(s -> new SerieAnterior(s.getOrdem(), s.getReps(), s.getCarga(), s.getTipo()))
						.toList());
	}
}
