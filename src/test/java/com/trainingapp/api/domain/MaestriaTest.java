package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.repository.SeriesExercicio;
import com.trainingapp.api.repository.SeriesTreino;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MaestriaTest {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
	private static final LocalDate HOJE = LocalDate.of(2026, 12, 3);

	private static SeriesTreino treino(UUID id, Equipamento equipamento, LocalDate dia, long series, String carga, int reps) {
		return new SeriesTreino(id, equipamento, dia.atTime(23, 30).atZone(FUSO).toInstant(), series,
				carga == null ? null : new BigDecimal(carga), reps);
	}

	private static SeriesExercicio feito(GrupoMuscular grupo, long series, LocalDate dia) {
		return new SeriesExercicio(UUID.randomUUID(), "x", grupo, series, dia.atTime(23, 30).atZone(FUSO).toInstant());
	}

	@Test
	void grupoSomaSeusExerciciosEContaDiasPeloUltimoTreinoNoFuso() {
		List<Maestria.Grupo> grupos = Maestria.grupos(List.of(feito(GrupoMuscular.PEITO, 20, HOJE.minusDays(5)),
				feito(GrupoMuscular.PEITO, 15, HOJE.minusDays(1)), feito(GrupoMuscular.COSTAS, 3, HOJE)), Map.of(), HOJE, FUSO);

		assertThat(grupos).hasSize(GrupoMuscular.values().length);
		Maestria.Grupo peito = grupos.get(GrupoMuscular.PEITO.ordinal());
		assertThat(peito).isEqualTo(new Maestria.Grupo(GrupoMuscular.PEITO, 35, 1));
		// 23:30 em São Paulo já é o dia seguinte em UTC: o dia vem do fuso da API.
		assertThat(grupos.get(GrupoMuscular.COSTAS.ordinal()).diasSemTreino()).isZero();
		assertThat(grupos.get(GrupoMuscular.PANTURRILHA.ordinal()))
				.isEqualTo(new Maestria.Grupo(GrupoMuscular.PANTURRILHA, 0, null));
	}

	@Test
	void secundarioSomaSerieFracionadaESoZeraOsDiasComPesoMeio() {
		SeriesExercicio supino = feito(GrupoMuscular.PEITO, 30, HOJE.minusDays(1));
		SeriesExercicio rosca = feito(GrupoMuscular.BICEPS, 8, HOJE);
		Map<UUID, List<Maestria.Secundario>> secundarios = Map.of(
				supino.exercicioId(), List.of(new Maestria.Secundario(GrupoMuscular.OMBROS, 0.5), new Maestria.Secundario(GrupoMuscular.TRICEPS, 0.5)),
				rosca.exercicioId(), List.of(new Maestria.Secundario(GrupoMuscular.ANTEBRACO, 0.25)));

		List<Maestria.Grupo> grupos = Maestria.grupos(List.of(supino, rosca), secundarios, HOJE, FUSO);

		assertThat(grupos.get(GrupoMuscular.PEITO.ordinal()).series()).isEqualTo(30);
		assertThat(grupos.get(GrupoMuscular.TRICEPS.ordinal())).isEqualTo(new Maestria.Grupo(GrupoMuscular.TRICEPS, 15, 1));
		// 0,25 soma nas séries, mas o antebraço não conta como treinado na frequência.
		assertThat(grupos.get(GrupoMuscular.ANTEBRACO.ordinal())).isEqualTo(new Maestria.Grupo(GrupoMuscular.ANTEBRACO, 2, null));
		assertThat(Maestria.exercicios(List.of(supino), secundarios, Map.of()).getFirst().secundarios()).hasSize(2);
	}

	@Test
	void exerciciosDoMaisFeitoAoMenos() {
		List<Maestria.TotaisExercicio> lista = Maestria.exercicios(List.of(feito(GrupoMuscular.PEITO, 9, HOJE),
				feito(GrupoMuscular.PEITO, 400, HOJE), feito(GrupoMuscular.PEITO, 50, HOJE)), Map.of(), Map.of());

		assertThat(lista).extracting(Maestria.TotaisExercicio::series).containsExactly(400L, 50L, 9L);
	}

	@Test
	void periodoFiltraPorDiaNoFusoESomaSeriesECargas() {
		UUID supino = UUID.randomUUID();
		UUID barra = UUID.randomUUID();
		List<SeriesTreino> treinos = List.of(treino(supino, Equipamento.BARRA, HOJE.minusDays(20), 4, "90", 5),
				treino(supino, Equipamento.BARRA, HOJE.minusDays(6), 3, "80", 8), treino(supino, Equipamento.BARRA, HOJE, 3, "75", 10),
				treino(barra, Equipamento.PESO_CORPORAL, HOJE.minusDays(2), 2, null, 12));

		Map<UUID, Maestria.TotaisPeriodo> semana = Maestria.totaisPeriodo(treinos, HOJE.minusDays(6), HOJE, FUSO);
		assertThat(semana.get(supino)).isEqualTo(
				new Maestria.TotaisPeriodo(6, new BigDecimal("80"), new BigDecimal("75"), 10, 10, HOJE, false));
		assertThat(semana.get(barra)).isEqualTo(new Maestria.TotaisPeriodo(2, null, null, 12, 12, HOJE.minusDays(2), true));

		assertThat(Maestria.totaisPeriodo(treinos, null, null, FUSO).get(supino).cargaMaxima()).isEqualByComparingTo("90");
		assertThat(Maestria.totaisPeriodo(treinos, HOJE.minusDays(1), HOJE.minusDays(1), FUSO)).isEmpty();
	}
}
