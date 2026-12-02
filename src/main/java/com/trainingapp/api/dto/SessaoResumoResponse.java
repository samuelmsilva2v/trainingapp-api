package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.EstadoSessao;
import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.Sessao;
import com.trainingapp.api.model.enums.TipoSerie;
import com.trainingapp.api.service.GamificacaoService;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Sessão no histórico, com os totais calculados")
public record SessaoResumoResponse(
		UUID id,
		String planoNome,
		String diaNome,
		EstadoSessao estado,
		Instant iniciadaEm,
		Instant finalizadaEm,
		@Schema(description = "Quantidade de exercícios")
		int exercicios,
		@Schema(description = "Séries concluídas; um drop-set conta como uma série")
		int seriesConcluidas,
		@Schema(description = "Soma de carga × reps das séries concluídas, fora o peso corporal", example = "8450.00")
		BigDecimal volumeKg,
		@Schema(description = "Soma das reps concluídas em exercícios de peso corporal")
		int repsPesoCorporal,
		@Schema(description = "XP total do treino")
		int xpGanho,
		@Schema(description = "Parte do XP que veio do bônus de sequência")
		int xpStreak,
		int xpConquistas,
		int xpDesafios,
		@Schema(description = "Quantos recordes o treino bateu")
		int recordes) {

	public static SessaoResumoResponse de(Sessao s, GamificacaoService.Ganho ganho) {
		int series = 0;
		BigDecimal volume = BigDecimal.ZERO;
		int repsPesoCorporal = 0;
		for (ExercicioSessao e : s.getExercicios()) {
			boolean pesoCorporal = e.getExercicio().isPesoCorporal();
			for (SerieSessao r : e.getSeries()) {
				if (!r.isConcluida()) {
					continue;
				}
				if (r.getTipo() != TipoSerie.DROP) {
					series++;
				}
				if (pesoCorporal) {
					repsPesoCorporal += r.getReps() == null ? 0 : r.getReps();
				}
				else if (r.getCarga() != null && r.getReps() != null) {
					volume = volume.add(r.getCarga().multiply(BigDecimal.valueOf(r.getReps())));
				}
			}
		}
		return new SessaoResumoResponse(s.getId(), s.getPlanoNome(), s.getDiaNome(), s.getEstado(), s.getIniciadaEm(),
				s.getFinalizadaEm(), s.getExercicios().size(), series, volume, repsPesoCorporal, ganho.xp(), ganho.xpStreak(), ganho.xpConquistas(), ganho.xpDesafios(),
				ganho.recordes().size());
	}
}
