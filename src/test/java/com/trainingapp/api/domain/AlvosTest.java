package com.trainingapp.api.domain;

import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.TipoSerie;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AlvosTest {

	private static SerieSessao serie(TipoSerie tipo, String carga, int reps, boolean concluida) {
		SerieSessao s = new SerieSessao();
		s.setTipo(tipo);
		s.setCarga(new BigDecimal(carga));
		s.setReps(reps);
		s.setConcluida(concluida);
		return s;
	}

	private static SerieSessao feita(String carga, int reps) {
		return serie(TipoSerie.NORMAL, carga, reps, true);
	}

	/** Meta 2 x 8-12 com o alvo dado. */
	private static String novo(String alvo, Equipamento equipamento, SerieSessao... series) {
		Exercicio x = new Exercicio();
		x.setEquipamento(equipamento);
		ExercicioSessao e = new ExercicioSessao();
		e.setExercicio(x);
		e.setMetaSeries(2);
		e.setMetaRepsMin(8);
		e.setMetaRepsMax(12);
		e.setMetaCarga(alvo == null ? null : new BigDecimal(alvo));
		e.setSeries(new ArrayList<>(List.of(series)));
		BigDecimal n = Alvos.novo(e);
		return n == null ? null : n.stripTrailingZeros().toPlainString();
	}

	private static String novo(String alvo, SerieSessao... series) {
		return novo(alvo, Equipamento.MAQUINA, series);
	}

	@Test
	void maximoDaFaixaEmTodasSobeParaOProximoMultiploDe5() {
		assertThat(novo("20", feita("20", 12), feita("20", 12))).isEqualTo("25");
		assertThat(novo("22.5", feita("22.5", 12), feita("22.5", 13))).isEqualTo("25");
		assertThat(novo("1.5", feita("1.5", 12), feita("1.5", 12))).isEqualTo("5");
	}

	@Test
	void naoSobeSemOMaximoEmTodasAsSeries() {
		assertThat(novo("20", feita("20", 12), feita("20", 11))).isNull();
		assertThat(novo("20", feita("20", 12))).isNull();
		assertThat(novo("20", feita("20", 12), serie(TipoSerie.NORMAL, "20", 12, false))).isNull();
	}

	@Test
	void cargaAcimaDoAlvoComOMinimoViraOAlvoArredondadoParaCima() {
		assertThat(novo("20", feita("22.5", 8), feita("22.5", 9))).isEqualTo("25");
		assertThat(novo("20", feita("25", 8), feita("30", 8))).isEqualTo("25");
		assertThat(novo("20", feita("22.5", 8), feita("22.5", 7))).isNull();
	}

	@Test
	void dropsNaoContamEPesoCorporalESemAlvoFicamDeFora() {
		assertThat(novo("20", feita("20", 12), serie(TipoSerie.DROP, "15", 6, true), feita("20", 12))).isEqualTo("25");
		assertThat(novo("20", Equipamento.PESO_CORPORAL, feita("20", 12), feita("20", 12))).isNull();
		assertThat(novo(null, feita("20", 12), feita("20", 12))).isNull();
	}
}
