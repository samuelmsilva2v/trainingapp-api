package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.model.enums.TipoSerie;
import com.trainingapp.api.repository.ExercicioDoTreino;
import com.trainingapp.api.repository.TreinoDaConta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class HistoricoDeTreinos {

	private HistoricoDeTreinos() {
	}

	public record Totais(long toneladas, boolean treinoPesado, int variedade, boolean corpoCompleto, boolean rotacaoCompleta,
			boolean clube100, int dropSets, boolean madrugador, boolean coruja, boolean anoNovo, boolean maisForte,
			long repsPesoCorporal, int serieLonga) {

		static final Totais ZERO = new Totais(0, false, 0, false, false, false, 0, false, false, false, false, 0, 0);
	}

	static final BigDecimal TREINO_PESADO_KG = new BigDecimal("10000");
	static final BigDecimal CLUBE_KG = new BigDecimal("100");
	private static final int MACROGRUPOS = 6;

	static String macrogrupo(GrupoMuscular grupo) {
		return switch (grupo) {
			case PEITO -> "peito";
			case COSTAS -> "costas";
			case OMBROS -> "ombros";
			case BICEPS, TRICEPS -> "bracos";
			case QUADRICEPS, POSTERIORES, GLUTEOS -> "pernas";
			case ABDOMEN -> "abdomen";
			default -> null;
		};
	}

	public static Totais de(List<TreinoDaConta> treinos, Set<UUID> validos, List<ExercicioDoTreino> exercicios, List<UUID> blocosComDrop,
			NavigableMap<LocalDate, BigDecimal> pesoAte, Map<UUID, Integer> diasPorPlano, ZoneId fuso) {
		Map<UUID, LocalDate> diaDoTreino = new HashMap<>();
		for (TreinoDaConta t : treinos) {
			if (t.finalizadaEm() != null) {
				diaDoTreino.put(t.id(), t.finalizadaEm().atZone(fuso).toLocalDate());
			}
		}
		List<ExercicioDoTreino> validosEx = exercicios.stream().filter(e -> validos.contains(e.sessaoId())).toList();

		BigDecimal volume = BigDecimal.ZERO;
		Map<UUID, BigDecimal> volumePorTreino = new HashMap<>();
		Set<UUID> distintos = new HashSet<>();
		Map<LocalDate, Set<String>> macrogruposPorSemana = new HashMap<>();
		boolean clube100 = false;
		boolean maisForte = false;
		long repsPesoCorporal = 0;
		int serieLonga = 0;
		for (ExercicioDoTreino e : validosEx) {
			boolean pesoCorporal = e.equipamento() == Equipamento.PESO_CORPORAL;
			if (pesoCorporal) {
				repsPesoCorporal += e.reps() == null ? 0 : e.reps();
				serieLonga = Math.max(serieLonga, e.maisReps() == null ? 0 : e.maisReps());
			}
			BigDecimal v = pesoCorporal || e.volume() == null ? BigDecimal.ZERO : e.volume();
			volume = volume.add(v);
			volumePorTreino.merge(e.sessaoId(), v, BigDecimal::add);
			distintos.add(e.exercicioId());
			LocalDate dia = diaDoTreino.get(e.sessaoId());
			String macro = macrogrupo(e.grupo());
			if (dia != null && macro != null) {
				macrogruposPorSemana.computeIfAbsent(Desafios.inicioDaSemana(dia), s -> new HashSet<>()).add(macro);
			}
			if (e.equipamento() == Equipamento.BARRA && e.maiorCarga() != null) {
				clube100 |= e.maiorCarga().compareTo(CLUBE_KG) >= 0;
				Map.Entry<LocalDate, BigDecimal> peso = dia == null ? null : pesoAte.floorEntry(dia);
				maisForte |= peso != null && e.maiorCarga().compareTo(peso.getValue()) >= 0;
			}
		}

		boolean madrugador = false;
		boolean coruja = false;
		boolean anoNovo = false;
		for (TreinoDaConta t : treinos) {
			if (t.finalizadaEm() == null) {
				continue;
			}
			ZonedDateTime fim = t.finalizadaEm().atZone(fuso);
			madrugador |= fim.toLocalTime().isBefore(LocalTime.of(6, 0));
			coruja |= fim.toLocalTime().isAfter(LocalTime.of(22, 0));
			anoNovo |= fim.getMonthValue() == 1 && fim.getDayOfMonth() == 1;
		}

		return new Totais(volume.divideToIntegralValue(new BigDecimal(1000)).longValue(),
				volumePorTreino.values().stream().anyMatch(v -> v.compareTo(TREINO_PESADO_KG) >= 0),
				distintos.size(),
				macrogruposPorSemana.values().stream().anyMatch(s -> s.size() >= MACROGRUPOS),
				rotacaoCompleta(treinos.stream().filter(t -> validos.contains(t.id()) && t.finalizadaEm() != null).toList(), diasPorPlano),
				clube100,
				(int) blocosComDrop.stream().filter(validos::contains).count(),
				madrugador, coruja, anoNovo, maisForte, repsPesoCorporal, serieLonga);
	}

	static boolean rotacaoCompleta(List<TreinoDaConta> validos, Map<UUID, Integer> diasPorPlano) {
		UUID plano = null;
		int esperado = 0;
		for (TreinoDaConta t : validos.stream().sorted(Comparator.comparing(TreinoDaConta::finalizadaEm)).toList()) {
			Integer dias = t.planoId() == null ? null : diasPorPlano.get(t.planoId());
			if (dias == null || dias < 2) {
				plano = null;
				continue;
			}
			if (t.diaOrdem() == 0) {
				plano = t.planoId();
				esperado = 1;
			}
			else if (Objects.equals(t.planoId(), plano) && t.diaOrdem() == esperado) {
				esperado++;
			}
			else {
				plano = null;
				continue;
			}
			if (esperado == dias) {
				return true;
			}
		}
		return false;
	}

	public static List<UUID> blocosComDrop(List<Object[]> linhas) {
		List<UUID> blocos = new ArrayList<>();
		Object exercicio = null;
		boolean contado = true;
		for (Object[] l : linhas) {
			if (!Objects.equals(l[1], exercicio)) {
				exercicio = l[1];
				contado = true;
			}
			if (l[3] != TipoSerie.DROP) {
				contado = false;
			}
			else if (!contado && Boolean.TRUE.equals(l[4])) {
				blocos.add((UUID) l[0]);
				contado = true;
			}
		}
		return blocos;
	}

	public static Set<UUID> validos(Map<UUID, Integer> saldoDeSeriesPorSessao) {
		return saldoDeSeriesPorSessao.entrySet().stream().filter(s -> s.getValue() > 0).map(Map.Entry::getKey)
				.collect(Collectors.toSet());
	}
}
