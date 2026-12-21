package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.repository.SeriesExercicio;
import com.trainingapp.api.repository.SeriesTreino;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Séries concluídas por grupo muscular e por exercício (api#53; o nível do grupo e o selo do exercício saíram em 2026-12-15). A série vale 1 para o grupo
 * principal do exercício e o peso do secundário (0,5 ou 0,25) para cada um dos outros: contagem fracionada.
 */
public final class Maestria {

	private Maestria() {
	}

	/** Secundário com peso a partir do qual o grupo conta como treinado na frequência (zera os dias sem treino). */
	static final double PESO_FREQUENCIA = 0.5;

	@Schema(name = "MaestriaSecundario", description = "Grupo que o exercício também trabalha, com o peso da série")
	public record Secundario(GrupoMuscular grupo, double fator) {
	}

	@Schema(description = "Maestria de um grupo muscular")
	public record Grupo(
			GrupoMuscular grupo,
			@Schema(description = "Séries do grupo: 1 por série como principal, o peso (0,5 ou 0,25) como secundário") double series,
			@Schema(description = "Dias desde o último treino com o grupo (principal ou secundário de 0,5); nulo = nunca treinado") Integer diasSemTreino) {
	}

	@Schema(description = "Maestria de um exercício")
	public record TotaisExercicio(
			UUID exercicioId,
			String nome,
			GrupoMuscular grupo,
			@Schema(description = "Grupos que ele também trabalha, do que mais trabalha ao que menos") List<Secundario> secundarios,
			long series,
			@Schema(description = "Séries e cargas no período pedido; nulo se não foi feito nele") TotaisPeriodo periodo) {
	}

	@Schema(name = "MaestriaNoPeriodo", description = "Um exercício no período: séries normais concluídas e cargas")
	public record TotaisPeriodo(
			long series,
			@Schema(description = "Maior carga do período; nulo no peso corporal") BigDecimal cargaMaxima,
			@Schema(description = "Maior carga do último treino do período; nulo no peso corporal") BigDecimal ultimaCarga,
			@Schema(description = "Mais reps numa série no período") Integer repsMaximas,
			@Schema(description = "Mais reps numa série do último treino do período") Integer ultimasReps,
			@Schema(description = "Dia do último treino do período, no fuso da API") LocalDate ultimoTreino,
			boolean pesoCorporal) {
	}

	/** Agrega os treinos de {@code de} a {@code ate} (dias inclusivos no fuso; nulo = sem limite) por exercício. */
	public static Map<UUID, TotaisPeriodo> totaisPeriodo(List<SeriesTreino> treinos, LocalDate de, LocalDate ate, ZoneId fuso) {
		Map<UUID, List<SeriesTreino>> porExercicio = new HashMap<>();
		for (SeriesTreino t : treinos) {
			LocalDate dia = t.finalizadoEm().atZone(fuso).toLocalDate();
			if ((de == null || !dia.isBefore(de)) && (ate == null || !dia.isAfter(ate))) {
				porExercicio.computeIfAbsent(t.exercicioId(), k -> new ArrayList<>()).add(t);
			}
		}
		Map<UUID, TotaisPeriodo> resultado = new HashMap<>();
		porExercicio.forEach((id, lista) -> {
			SeriesTreino ultimo = lista.stream().max(Comparator.comparing(SeriesTreino::finalizadoEm)).orElseThrow();
			boolean pesoCorporal = ultimo.equipamento() == Equipamento.PESO_CORPORAL;
			BigDecimal cargaMaxima = lista.stream().map(SeriesTreino::maiorCarga).filter(Objects::nonNull)
					.max(Comparator.naturalOrder()).orElse(null);
			Integer repsMaximas = lista.stream().map(SeriesTreino::maisReps).filter(Objects::nonNull)
					.max(Comparator.naturalOrder()).orElse(null);
			resultado.put(id, new TotaisPeriodo(lista.stream().mapToLong(SeriesTreino::series).sum(),
					pesoCorporal ? null : cargaMaxima, pesoCorporal ? null : ultimo.maiorCarga(), repsMaximas, ultimo.maisReps(),
					ultimo.finalizadoEm().atZone(fuso).toLocalDate(), pesoCorporal));
		});
		return resultado;
	}

	/** Os 18 grupos, na ordem do enum, mesmo os nunca treinados. {@code secundarios}: por id de exercício. */
	public static List<Grupo> grupos(List<SeriesExercicio> exercicios, Map<UUID, List<Secundario>> secundarios, LocalDate hoje,
			ZoneId fuso) {
		Map<GrupoMuscular, Double> series = new HashMap<>();
		Map<GrupoMuscular, LocalDate> ultimo = new HashMap<>();
		for (SeriesExercicio e : exercicios) {
			LocalDate dia = e.ultimoTreino().atZone(fuso).toLocalDate();
			List<Secundario> partes = new ArrayList<>(List.of(new Secundario(e.grupo(), 1)));
			partes.addAll(secundarios.getOrDefault(e.exercicioId(), List.of()));
			for (Secundario p : partes) {
				series.merge(p.grupo(), e.series() * p.fator(), Double::sum);
				if (p.fator() >= PESO_FREQUENCIA) {
					ultimo.merge(p.grupo(), dia, (a, b) -> a.isAfter(b) ? a : b);
				}
			}
		}
		return Arrays.stream(GrupoMuscular.values()).map(g -> {
			double total = series.getOrDefault(g, 0.0);
			Integer dias = ultimo.containsKey(g) ? (int) ChronoUnit.DAYS.between(ultimo.get(g), hoje) : null;
			return new Grupo(g, total, dias);
		}).toList();
	}

	/** Só os exercícios com séries, do mais feito ao menos; as séries são do histórico todo. */
	public static List<TotaisExercicio> exercicios(List<SeriesExercicio> exercicios, Map<UUID, List<Secundario>> secundarios,
			Map<UUID, TotaisPeriodo> periodo) {
		return exercicios.stream().sorted(Comparator.comparing(SeriesExercicio::series).reversed()).map(e -> {
			return new TotaisExercicio(e.exercicioId(), e.nome(), e.grupo(), secundarios.getOrDefault(e.exercicioId(), List.of()),
					e.series(), periodo.get(e.exercicioId()));
		}).toList();
	}
}
