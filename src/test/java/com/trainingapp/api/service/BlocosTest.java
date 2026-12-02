package com.trainingapp.api.service;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.enums.TipoSerie;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BlocosTest {

	private static SerieSessao serie(TipoSerie tipo, String carga, Integer reps, boolean concluida) {
		SerieSessao s = new SerieSessao();
		s.setTipo(tipo);
		s.setCarga(carga == null ? null : new BigDecimal(carga));
		s.setReps(reps);
		s.setConcluida(concluida);
		return s;
	}

	private static SerieSessao feita(String carga, int reps) {
		return serie(TipoSerie.NORMAL, carga, reps, true);
	}

	private static ExercicioSessao exercicio(int tier, Equipamento equipamento, SerieSessao... series) {
		Exercicio x = new Exercicio();
		x.setId(UUID.randomUUID());
		x.setTier(tier);
		x.setEquipamento(equipamento);
		ExercicioSessao e = new ExercicioSessao();
		e.setId(UUID.randomUUID());
		e.setExercicio(x);
		e.setSeries(new ArrayList<>(List.of(series)));
		return e;
	}

	private static Map<UUID, Blocos.Xp> xp(List<ExercicioSessao> exercicios, List<SerieSessao> anterior) {
		return Blocos.xpDaSessao(exercicios, e -> anterior);
	}

	@Test
	void cadaSerieConcluidaValeABaseDoTier() {
		ExercicioSessao e = exercicio(3, Equipamento.BARRA, feita("100", 5), feita("20", 15),
				serie(TipoSerie.NORMAL, "100", 5, false), feita("100", 0));
		assertThat(xp(List.of(e), List.of()).get(e.getId())).isEqualTo(new Blocos.Xp(24, 0));
	}

	@Test
	void dropSetEUmaSerieComMais25PorCentoPorDrop() {
		ExercicioSessao e = exercicio(2, Equipamento.HALTERES, feita("20", 8),
				serie(TipoSerie.DROP, "16", 10, true), serie(TipoSerie.DROP, "12", null, true));
		assertThat(xp(List.of(e), List.of()).get(e.getId()).series()).isEqualTo(11);
	}

	@Test
	void progressoDaMetadeDaBaseQuandoSuperaAMesmaSerieDoUltimoTreino() {
		ExercicioSessao e = exercicio(2, Equipamento.BARRA, feita("62.5", 8), feita("60", 8), feita("60", 9));
		List<SerieSessao> antes = List.of(feita("60", 8), feita("60", 8));
		assertThat(xp(List.of(e), antes).get(e.getId())).isEqualTo(new Blocos.Xp(27, 5));
	}

	@Test
	void pesoCorporalProgrideComMaisReps() {
		ExercicioSessao e = exercicio(3, Equipamento.PESO_CORPORAL, feita(null, 11), feita(null, 10));
		assertThat(xp(List.of(e), List.of(feita(null, 10), feita(null, 10))).get(e.getId())).isEqualTo(new Blocos.Xp(24, 6));
	}

	@Test
	void alemDe6SeriesNoExercicioOuDe35NoTreinoValeMetade() {
		SerieSessao[] oito = new SerieSessao[8];
		for (int i = 0; i < 8; i++) {
			oito[i] = feita("50", 10);
		}
		ExercicioSessao e = exercicio(2, Equipamento.BARRA, oito);
		assertThat(xp(List.of(e), List.of()).get(e.getId()).series()).isEqualTo(6 * 9 + 2 * 5);

		List<ExercicioSessao> treino = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			treino.add(exercicio(1, Equipamento.CABO, feita("10", 10), feita("10", 10), feita("10", 10), feita("10", 10),
					feita("10", 10), feita("10", 10)));
		}
		// 36 series: as 35 primeiras valem 6, a ultima 3.
		assertThat(xp(treino, List.of()).values().stream().mapToInt(Blocos.Xp::series).sum()).isEqualTo(35 * 6 + 3);
	}
}
