package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.repository.SeriesDoExercicio;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Nivel por grupo muscular e selo por exercicio, contados em series concluidas (api#53). */
public final class Maestria {

	private Maestria() {
	}

	public enum Selo {
		BRONZE(10), PRATA(50), OURO(150), PLATINA(400);

		public final int series;

		Selo(int series) {
			this.series = series;
		}
	}

	@Schema(description = "Maestria de um grupo muscular")
	public record Grupo(
			GrupoMuscular grupo,
			@Schema(description = "Séries concluídas do grupo (drop-set conta uma)") long series,
			int nivel,
			@Schema(description = "Séries em que o nível atual começou") long seriesInicioNivel,
			@Schema(description = "Séries para o próximo nível") long seriesProximoNivel,
			@Schema(description = "Dias desde o último treino com o grupo; nulo = nunca treinado") Integer diasSemTreino) {
	}

	@Schema(description = "Maestria de um exercício")
	public record DoExercicio(
			UUID exercicioId,
			String nome,
			GrupoMuscular grupo,
			long series,
			@Schema(description = "Nulo antes do bronze") Selo selo,
			@Schema(description = "Séries para o próximo selo; nulo na platina") Integer seriesProximoSelo) {
	}

	/** Curva do nivel da conta dividida por 10: 10 x n^1,5 series (nivel 2 em 29, 5 em 112, 10 em 317). */
	static long seriesParaNivel(int nivel) {
		return nivel <= 1 ? 0 : (long) Math.ceil(10 * Math.pow(nivel, 1.5));
	}

	static int nivel(long series) {
		int nivel = 1;
		while (seriesParaNivel(nivel + 1) <= series) {
			nivel++;
		}
		return nivel;
	}

	static Selo selo(long series) {
		Selo atual = null;
		for (Selo s : Selo.values()) {
			if (series >= s.series) {
				atual = s;
			}
		}
		return atual;
	}

	/** Os 18 grupos, na ordem do enum, mesmo os nunca treinados. */
	public static List<Grupo> grupos(List<SeriesDoExercicio> exercicios, LocalDate hoje, ZoneId fuso) {
		return Arrays.stream(GrupoMuscular.values()).map(g -> {
			List<SeriesDoExercicio> doGrupo = exercicios.stream().filter(e -> e.grupo() == g).toList();
			long series = doGrupo.stream().mapToLong(SeriesDoExercicio::series).sum();
			Integer dias = doGrupo.stream().map(e -> e.ultimoTreino().atZone(fuso).toLocalDate()).max(Comparator.naturalOrder())
					.map(d -> (int) ChronoUnit.DAYS.between(d, hoje)).orElse(null);
			int nivel = nivel(series);
			return new Grupo(g, series, nivel, seriesParaNivel(nivel), seriesParaNivel(nivel + 1), dias);
		}).toList();
	}

	/** So os exercicios com series, do mais feito ao menos. */
	public static List<DoExercicio> exercicios(List<SeriesDoExercicio> exercicios) {
		return exercicios.stream().sorted(Comparator.comparing(SeriesDoExercicio::series).reversed()).map(e -> {
			Selo selo = selo(e.series());
			Selo proximo = selo == null ? Selo.BRONZE : selo == Selo.PLATINA ? null : Selo.values()[selo.ordinal() + 1];
			return new DoExercicio(e.exercicioId(), e.nome(), e.grupo(), e.series(), selo, proximo == null ? null : proximo.series);
		}).toList();
	}
}
