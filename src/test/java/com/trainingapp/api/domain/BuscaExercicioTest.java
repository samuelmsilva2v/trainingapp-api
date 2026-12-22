package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.GrupoMuscular;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class BuscaExercicioTest {

	@ParameterizedTest
	@CsvSource({
			"agachamento com barra, Agachamento livre com barra, QUADRICEPS",
			"BARRA supino, Supino reto com barra, PEITO",
			"supino halteres, Supino unilateral com halter, PEITO",
			"flexao de bracos, Flexão de braço, PEITO",
			"pull up, Barra fixa pronada (pull-up), COSTAS",
			"voador, Crucifixo na máquina (peck deck), PEITO",
			"avanço com halteres, Afundo com halteres, QUADRICEPS",
			"triceps polia, Tríceps pulley, TRICEPS",
			"biceps, Rosca direta com barra, BICEPS",
			"ombro, Face pull na polia, OMBROS",
			"pernas, Leg press, QUADRICEPS",
			"de, Desenvolvimento Arnold, OMBROS",
			"'  ', Leg press, QUADRICEPS",
			"(, Leg press, QUADRICEPS" })
	void acha(String busca, String nome, GrupoMuscular grupo) {
		assertThat(BuscaExercicio.relevancia(busca, nome, grupo)).isPresent();
	}

	@ParameterizedTest
	@CsvSource({
			"supino halteres, Supino reto com barra, PEITO",
			"rosca, Tríceps corda na polia, TRICEPS",
			"xyz, Leg press, QUADRICEPS" })
	void naoAcha(String busca, String nome, GrupoMuscular grupo) {
		assertThat(BuscaExercicio.relevancia(busca, nome, grupo)).isEmpty();
	}

	@Test
	void nomeQueComecaPelaBuscaVemAntesEApelidoVemDepois() {
		int comeca = BuscaExercicio.relevancia("barra", "Barra fixa com peso", GrupoMuscular.COSTAS).orElseThrow();
		int contem = BuscaExercicio.relevancia("barra", "Afundo com barra", GrupoMuscular.QUADRICEPS).orElseThrow();
		int apelido = BuscaExercicio.relevancia("afundo", "Passada com barra", GrupoMuscular.QUADRICEPS).orElseThrow();
		assertThat(comeca).isLessThan(contem);
		assertThat(contem).isLessThan(apelido);
	}
}
