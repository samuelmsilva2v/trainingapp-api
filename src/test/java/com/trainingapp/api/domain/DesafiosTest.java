package com.trainingapp.api.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DesafiosTest {

	private static final LocalDate QUARTA = LocalDate.of(2026, 10, 28);
	private static final UUID USUARIO = UUID.fromString("3f2b8c1e-9a4d-4e6f-8b7a-1c2d3e4f5a6b");

	private static Desafios.Desafio desafio(String codigo) {
		return Desafios.TODOS.stream().filter(d -> d.codigo().equals(codigo)).findFirst().orElseThrow();
	}

	private static Desafios.Semana dias(Set<LocalDate> dias) {
		return new Desafios.Semana(dias, 0, 0, 0, List.of());
	}

	private static Desafios.Treino treino(int series, boolean pernas, String kg, long minutos, boolean completo, String... macros) {
		return new Desafios.Treino(series, Set.of(macros), pernas, new BigDecimal(kg), minutos, completo);
	}

	@Test
	void catalogoTemDezOnzeEDezDesafiosComCodigosUnicos() {
		assertThat(Desafios.TODOS.stream().filter(d -> d.dificuldade() == 1)).hasSize(10);
		assertThat(Desafios.TODOS.stream().filter(d -> d.dificuldade() == 2)).hasSize(11);
		assertThat(Desafios.TODOS.stream().filter(d -> d.dificuldade() == 3)).hasSize(10);
		assertThat(Desafios.TODOS.stream().map(Desafios.Desafio::codigo).distinct()).hasSameSizeAs(Desafios.TODOS);
		assertThat(desafio("TRES_TREINOS").xp()).isEqualTo(20);
		assertThat(desafio("UM_RECORDE").xp()).isEqualTo(35);
		assertThat(desafio("TREINO_1H").xp()).isEqualTo(60);
	}

	@Test
	void codigoDoEventoIdentificaDesafioESemana() {
		assertThat(Desafios.codigo(desafio("TRES_TREINOS"), QUARTA)).isEqualTo("TRES_TREINOS:2026-W44");
		assertThat(Desafios.deCodigo("TRES_TREINOS:2026-W44")).isEqualTo(desafio("TRES_TREINOS"));
		assertThat(Desafios.fimDaSemana(QUARTA)).isEqualTo(LocalDate.of(2026, 11, 1));
	}

	@Test
	void sorteioTrazUmDeCadaDificuldadeEEFixoNaSemana() {
		List<Desafios.Desafio> semana = Desafios.daSemana(USUARIO, QUARTA);
		assertThat(semana).extracting(Desafios.Desafio::dificuldade).containsExactly(1, 2, 3);
		assertThat(Desafios.daSemana(USUARIO, LocalDate.of(2026, 10, 26))).isEqualTo(semana);
		assertThat(Desafios.daSemana(USUARIO, LocalDate.of(2026, 11, 1))).isEqualTo(semana);
	}

	@Test
	void sorteioNaoRepeteASemanaAnteriorNemAFamiliaNaSemanaEPassaPorTodos() {
		for (int u = 0; u < 50; u++) {
			UUID usuario = UUID.randomUUID();
			List<List<Desafios.Desafio>> semanas = new ArrayList<>();
			for (int w = 0; w < 120; w++) {
				semanas.add(Desafios.daSemana(usuario, QUARTA.plusWeeks(w)));
			}
			for (List<Desafios.Desafio> semana : semanas) {
				assertThat(semana.stream().map(d -> d.medida().familia()).distinct()).hasSize(3);
			}
			for (int w = 1; w < semanas.size(); w++) {
				for (int n = 0; n < 3; n++) {
					assertThat(semanas.get(w).get(n)).isNotEqualTo(semanas.get(w - 1).get(n));
				}
			}
			// 30 semanas seguidas passam por todos os desafios de cada dificuldade (ciclos de 10 e 11).
			Set<Desafios.Desafio> vistos = new HashSet<>();
			semanas.subList(0, 30).forEach(vistos::addAll);
			assertThat(vistos).hasSameSizeAs(Desafios.TODOS);
		}
	}

	@Test
	void usuariosDiferentesRecebemSorteiosDiferentes() {
		Set<List<Desafios.Desafio>> sorteios = new HashSet<>();
		for (int u = 0; u < 30; u++) {
			sorteios.add(Desafios.daSemana(UUID.randomUUID(), QUARTA));
		}
		assertThat(sorteios.size()).isGreaterThan(10);
	}

	@Test
	void treinosContamSoOsDiasDaSemanaComTetoNaMeta() {
		Set<LocalDate> dias = Set.of(LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 28));
		assertThat(Desafios.progresso(desafio("TRES_TREINOS"), dias(dias), QUARTA)).isEqualTo(2);
		Set<LocalDate> cinco = Set.of(LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 28),
				LocalDate.of(2026, 10, 29), LocalDate.of(2026, 10, 30));
		assertThat(Desafios.progresso(desafio("TRES_TREINOS"), dias(cinco), QUARTA)).isEqualTo(3);
		assertThat(Desafios.progresso(desafio("TRES_DIAS_SEGUIDOS"), dias(cinco), QUARTA)).isEqualTo(3);
	}

	@Test
	void diasSeguidosEFimDeSemanaNaoAtravessamASemana() {
		Desafios.Desafio seguidos = desafio("DOIS_DIAS_SEGUIDOS");
		assertThat(Desafios.progresso(seguidos, dias(Set.of(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2))), QUARTA)).isEqualTo(1);
		assertThat(Desafios.progresso(seguidos, dias(Set.of(LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 28))), QUARTA)).isEqualTo(1);
		assertThat(Desafios.progresso(seguidos, dias(Set.of(LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 28))), QUARTA)).isEqualTo(2);

		Desafios.Desafio fds = desafio("FIM_DE_SEMANA");
		assertThat(Desafios.progresso(fds, dias(Set.of(LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 30))), QUARTA)).isZero();
		assertThat(Desafios.progresso(fds, dias(Set.of(LocalDate.of(2026, 10, 31))), QUARTA)).isEqualTo(1);
	}

	@Test
	void medidasDosTreinosDaSemana() {
		Desafios.Semana semana = new Desafios.Semana(Set.of(), 2, 1, 1, List.of(
				treino(20, true, "4500", 70, true, "pernas", "abdomen"),
				treino(26, false, "1800.5", 55, false, "peito", "bracos", "ombros")));

		assertThat(Desafios.progresso(desafio("SERIES_30"), semana, QUARTA)).isEqualTo(30);
		assertThat(Desafios.progresso(desafio("SERIES_60"), semana, QUARTA)).isEqualTo(46);
		assertThat(Desafios.progresso(desafio("TREINO_25_SERIES"), semana, QUARTA)).isEqualTo(25);
		assertThat(Desafios.progresso(desafio("GRUPOS_6"), semana, QUARTA)).isEqualTo(5);
		assertThat(Desafios.progresso(desafio("PERNAS_2"), semana, QUARTA)).isEqualTo(1);
		assertThat(Desafios.progresso(desafio("COMPLETOS_3"), semana, QUARTA)).isEqualTo(1);
		assertThat(Desafios.progresso(desafio("TONELADAS_10"), semana, QUARTA)).isEqualTo(6);
		assertThat(Desafios.progresso(desafio("HORAS_3"), semana, QUARTA)).isEqualTo(125);
		assertThat(Desafios.progresso(desafio("TREINO_1H"), semana, QUARTA)).isEqualTo(60);
		assertThat(Desafios.progresso(desafio("UM_RECORDE"), semana, QUARTA)).isEqualTo(1);
		assertThat(Desafios.progresso(desafio("TRES_RECORDES"), semana, QUARTA)).isEqualTo(2);
		assertThat(Desafios.progresso(desafio("PROGRESSO_2"), semana, QUARTA)).isEqualTo(1);
		assertThat(Desafios.progresso(desafio("EXERCICIO_NOVO"), semana, QUARTA)).isEqualTo(1);
	}
}
