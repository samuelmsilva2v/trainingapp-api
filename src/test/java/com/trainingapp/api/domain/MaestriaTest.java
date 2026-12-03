package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.repository.SeriesDoExercicio;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MaestriaTest {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
	private static final LocalDate HOJE = LocalDate.of(2026, 12, 3);

	private static SeriesDoExercicio feito(GrupoMuscular grupo, long series, LocalDate dia) {
		return new SeriesDoExercicio(UUID.randomUUID(), "x", grupo, series, dia.atTime(23, 30).atZone(FUSO).toInstant());
	}

	@Test
	void nivelSegueDezVezesNElevadoA1e5() {
		assertThat(Maestria.nivel(0)).isEqualTo(1);
		assertThat(Maestria.nivel(28)).isEqualTo(1);
		assertThat(Maestria.nivel(29)).isEqualTo(2);
		assertThat(Maestria.nivel(112)).isEqualTo(5);
		assertThat(Maestria.nivel(316)).isEqualTo(9);
		assertThat(Maestria.nivel(317)).isEqualTo(10);
		assertThat(Maestria.seriesParaNivel(1)).isZero();
		assertThat(Maestria.seriesParaNivel(20)).isEqualTo(895);
	}

	@Test
	void grupoSomaSeusExerciciosEContaDiasPeloUltimoTreinoNoFuso() {
		List<Maestria.Grupo> grupos = Maestria.grupos(List.of(feito(GrupoMuscular.PEITO, 20, HOJE.minusDays(5)),
				feito(GrupoMuscular.PEITO, 15, HOJE.minusDays(1)), feito(GrupoMuscular.COSTAS, 3, HOJE)), Map.of(), HOJE, FUSO);

		assertThat(grupos).hasSize(GrupoMuscular.values().length);
		Maestria.Grupo peito = grupos.get(GrupoMuscular.PEITO.ordinal());
		assertThat(peito).isEqualTo(new Maestria.Grupo(GrupoMuscular.PEITO, 35, 2, 29, 52, 1));
		// 23:30 em Sao Paulo ja e o dia seguinte em UTC: o dia vem do fuso da API.
		assertThat(grupos.get(GrupoMuscular.COSTAS.ordinal()).diasSemTreino()).isZero();
		assertThat(grupos.get(GrupoMuscular.PANTURRILHA.ordinal()))
				.isEqualTo(new Maestria.Grupo(GrupoMuscular.PANTURRILHA, 0, 1, 0, 29, null));
	}

	@Test
	void secundarioSomaSerieFracionadaESoZeraOsDiasComPesoMeio() {
		SeriesDoExercicio supino = feito(GrupoMuscular.PEITO, 30, HOJE.minusDays(1));
		SeriesDoExercicio rosca = feito(GrupoMuscular.BICEPS, 8, HOJE);
		Map<UUID, List<Maestria.Secundario>> secundarios = Map.of(
				supino.exercicioId(), List.of(new Maestria.Secundario(GrupoMuscular.OMBROS, 0.5), new Maestria.Secundario(GrupoMuscular.TRICEPS, 0.5)),
				rosca.exercicioId(), List.of(new Maestria.Secundario(GrupoMuscular.ANTEBRACO, 0.25)));

		List<Maestria.Grupo> grupos = Maestria.grupos(List.of(supino, rosca), secundarios, HOJE, FUSO);

		assertThat(grupos.get(GrupoMuscular.PEITO.ordinal()).series()).isEqualTo(30);
		assertThat(grupos.get(GrupoMuscular.TRICEPS.ordinal())).isEqualTo(new Maestria.Grupo(GrupoMuscular.TRICEPS, 15, 1, 0, 29, 1));
		// 0,25 soma no nivel, mas o antebraco nao conta como treinado na frequencia.
		assertThat(grupos.get(GrupoMuscular.ANTEBRACO.ordinal())).isEqualTo(new Maestria.Grupo(GrupoMuscular.ANTEBRACO, 2, 1, 0, 29, null));
		assertThat(Maestria.nivel(28.75)).isEqualTo(1);
		assertThat(Maestria.exercicios(List.of(supino), secundarios).getFirst().secundarios()).hasSize(2);
	}

	@Test
	void seloPorFaixaDeSeries() {
		List<Maestria.DoExercicio> lista = Maestria.exercicios(List.of(feito(GrupoMuscular.PEITO, 9, HOJE),
				feito(GrupoMuscular.PEITO, 400, HOJE), feito(GrupoMuscular.PEITO, 50, HOJE)), Map.of());

		assertThat(lista).extracting(Maestria.DoExercicio::series).containsExactly(400L, 50L, 9L);
		assertThat(lista).extracting(Maestria.DoExercicio::selo).containsExactly(Maestria.Selo.PLATINA, Maestria.Selo.PRATA, null);
		assertThat(lista).extracting(Maestria.DoExercicio::seriesProximoSelo).containsExactly(null, 150, 10);
	}
}
