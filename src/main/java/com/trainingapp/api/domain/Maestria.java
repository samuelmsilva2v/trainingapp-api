package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.repository.SeriesDoExercicio;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Nivel por grupo muscular e selo por exercicio, contados em series concluidas (api#53). A serie vale 1 para o grupo
 * principal do exercicio e o peso do secundario (0,5 ou 0,25) para cada um dos outros: contagem fracionada.
 */
public final class Maestria {

	private Maestria() {
	}

	/** Secundario com peso a partir do qual o grupo conta como treinado na frequencia (zera os dias sem treino). */
	static final double PESO_FREQUENCIA = 0.5;

	public enum Selo {
		BRONZE(10), PRATA(50), OURO(150), PLATINA(400);

		public final int series;

		Selo(int series) {
			this.series = series;
		}
	}

	@Schema(name = "MaestriaSecundario", description = "Grupo que o exercício também trabalha, com o peso da série")
	public record Secundario(GrupoMuscular grupo, double peso) {
	}

	@Schema(description = "Maestria de um grupo muscular")
	public record Grupo(
			GrupoMuscular grupo,
			@Schema(description = "Séries do grupo: 1 por série como principal, o peso (0,5 ou 0,25) como secundário") double series,
			int nivel,
			@Schema(description = "Séries em que o nível atual começou") long seriesInicioNivel,
			@Schema(description = "Séries para o próximo nível") long seriesProximoNivel,
			@Schema(description = "Dias desde o último treino com o grupo (principal ou secundário de 0,5); nulo = nunca treinado") Integer diasSemTreino) {
	}

	@Schema(description = "Maestria de um exercício")
	public record DoExercicio(
			UUID exercicioId,
			String nome,
			GrupoMuscular grupo,
			@Schema(description = "Grupos que ele também trabalha, do que mais trabalha ao que menos") List<Secundario> secundarios,
			long series,
			@Schema(description = "Nulo antes do bronze") Selo selo,
			@Schema(description = "Séries para o próximo selo; nulo na platina") Integer seriesProximoSelo) {
	}

	/** Curva do nivel da conta dividida por 10: 10 x n^1,5 series (nivel 2 em 29, 5 em 112, 10 em 317). */
	static long seriesParaNivel(int nivel) {
		return nivel <= 1 ? 0 : (long) Math.ceil(10 * Math.pow(nivel, 1.5));
	}

	static int nivel(double series) {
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

	/** Os 18 grupos, na ordem do enum, mesmo os nunca treinados. {@code secundarios}: por id de exercicio. */
	public static List<Grupo> grupos(List<SeriesDoExercicio> exercicios, Map<UUID, List<Secundario>> secundarios, LocalDate hoje,
			ZoneId fuso) {
		Map<GrupoMuscular, Double> series = new HashMap<>();
		Map<GrupoMuscular, LocalDate> ultimo = new HashMap<>();
		for (SeriesDoExercicio e : exercicios) {
			LocalDate dia = e.ultimoTreino().atZone(fuso).toLocalDate();
			List<Secundario> partes = new ArrayList<>(List.of(new Secundario(e.grupo(), 1)));
			partes.addAll(secundarios.getOrDefault(e.exercicioId(), List.of()));
			for (Secundario p : partes) {
				series.merge(p.grupo(), e.series() * p.peso(), Double::sum);
				if (p.peso() >= PESO_FREQUENCIA) {
					ultimo.merge(p.grupo(), dia, (a, b) -> a.isAfter(b) ? a : b);
				}
			}
		}
		return Arrays.stream(GrupoMuscular.values()).map(g -> {
			double total = series.getOrDefault(g, 0.0);
			Integer dias = ultimo.containsKey(g) ? (int) ChronoUnit.DAYS.between(ultimo.get(g), hoje) : null;
			int nivel = nivel(total);
			return new Grupo(g, total, nivel, seriesParaNivel(nivel), seriesParaNivel(nivel + 1), dias);
		}).toList();
	}

	/** So os exercicios com series, do mais feito ao menos; o selo conta so as series do proprio exercicio. */
	public static List<DoExercicio> exercicios(List<SeriesDoExercicio> exercicios, Map<UUID, List<Secundario>> secundarios) {
		return exercicios.stream().sorted(Comparator.comparing(SeriesDoExercicio::series).reversed()).map(e -> {
			Selo selo = selo(e.series());
			Selo proximo = selo == null ? Selo.BRONZE : selo == Selo.PLATINA ? null : Selo.values()[selo.ordinal() + 1];
			return new DoExercicio(e.exercicioId(), e.nome(), e.grupo(), secundarios.getOrDefault(e.exercicioId(), List.of()),
					e.series(), selo, proximo == null ? null : proximo.series);
		}).toList();
	}
}
