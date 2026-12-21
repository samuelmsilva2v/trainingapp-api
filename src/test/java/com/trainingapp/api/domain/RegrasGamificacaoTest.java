package com.trainingapp.api.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class RegrasGamificacaoTest {

	private static final LocalDate D = LocalDate.of(2026, 10, 1);

	private static BigDecimal kg(String v) {
		return v == null ? null : new BigDecimal(v);
	}

	@Test
	void serieValeABaseDoTierSemOlharCargaNemReps() {
		assertThat(RegrasGamificacao.xpBloco(1, 0, 1)).isEqualTo(6);
		assertThat(RegrasGamificacao.xpBloco(2, 0, 1)).isEqualTo(9);
		assertThat(RegrasGamificacao.xpBloco(3, 0, 1)).isEqualTo(12);
		assertThat(RegrasGamificacao.xpBase(0)).isEqualTo(6);
		assertThat(RegrasGamificacao.xpBase(9)).isEqualTo(12);
	}

	@Test
	void cadaDropSoma25PorCentoDaBase() {
		assertThat(RegrasGamificacao.xpBloco(3, 3, 1)).isEqualTo(21);
		assertThat(RegrasGamificacao.xpBloco(1, 1, 1)).isEqualTo(8);
	}

	@Test
	void alemDosTetosASerieValeMetade() {
		assertThat(RegrasGamificacao.fatorTetos(6, 35)).isEqualTo(1);
		assertThat(RegrasGamificacao.fatorTetos(7, 10)).isEqualTo(0.5);
		assertThat(RegrasGamificacao.fatorTetos(1, 36)).isEqualTo(0.5);
		assertThat(RegrasGamificacao.xpBloco(2, 0, 0.5)).isEqualTo(5);
		assertThat(RegrasGamificacao.xpProgresso(3, 1)).isEqualTo(6);
		assertThat(RegrasGamificacao.xpProgresso(1, 0.5)).isEqualTo(2);
	}

	@Test
	void progressoEMaisCargaComRepsIguaisOuMesmaCargaComMaisReps() {
		assertThat(RegrasGamificacao.progrediu(kg("62.5"), 8, kg("60"), 8, false)).isTrue();
		assertThat(RegrasGamificacao.progrediu(kg("60"), 9, kg("60"), 8, false)).isTrue();
		assertThat(RegrasGamificacao.progrediu(kg("60"), 8, kg("60"), 8, false)).isFalse();
		assertThat(RegrasGamificacao.progrediu(kg("62.5"), 7, kg("60"), 8, false)).isFalse();
		assertThat(RegrasGamificacao.progrediu(kg("57.5"), 12, kg("60"), 8, false)).isFalse();
		assertThat(RegrasGamificacao.progrediu(null, 12, null, 10, false)).isTrue();
	}

	@Test
	void pesoCorporalProgrideSoComMaisReps() {
		assertThat(RegrasGamificacao.progrediu(null, 11, null, 10, true)).isTrue();
		assertThat(RegrasGamificacao.progrediu(kg("10"), 10, null, 10, true)).isFalse();
	}

	@Test
	void conquistaValePelaFaixaEFaixaUnicaVale50() {
		assertThat(RegrasGamificacao.xpConquista(1, false)).isEqualTo(25);
		assertThat(RegrasGamificacao.xpConquista(2, false)).isEqualTo(50);
		assertThat(RegrasGamificacao.xpConquista(3, false)).isEqualTo(100);
		assertThat(RegrasGamificacao.xpConquista(4, false)).isEqualTo(150);
		assertThat(RegrasGamificacao.xpConquista(5, false)).isEqualTo(200);
		assertThat(RegrasGamificacao.xpConquista(1, true)).isEqualTo(50);
	}

	@Test
	void tituloMudaNosLimitesDeCadaFaixaDeNivel() {
		assertThat(RegrasGamificacao.titulo(1)).isEqualTo("Iniciante");
		assertThat(RegrasGamificacao.titulo(4)).isEqualTo("Iniciante");
		assertThat(RegrasGamificacao.titulo(5)).isEqualTo("Dedicado");
		assertThat(RegrasGamificacao.titulo(9)).isEqualTo("Dedicado");
		assertThat(RegrasGamificacao.titulo(10)).isEqualTo("Atleta");
		assertThat(RegrasGamificacao.titulo(19)).isEqualTo("Atleta");
		assertThat(RegrasGamificacao.titulo(20)).isEqualTo("Veterano");
		assertThat(RegrasGamificacao.titulo(29)).isEqualTo("Veterano");
		assertThat(RegrasGamificacao.titulo(30)).isEqualTo("Elite");
		assertThat(RegrasGamificacao.titulo(49)).isEqualTo("Elite");
		assertThat(RegrasGamificacao.titulo(50)).isEqualTo("Lenda");
		assertThat(RegrasGamificacao.titulo(80)).isEqualTo("Lenda");
	}

	@Test
	void bonusDeSequenciaComecaNoSegundoDiaETemTeto() {
		assertThat(RegrasGamificacao.xpSequencia(0)).isZero();
		assertThat(RegrasGamificacao.xpSequencia(1)).isZero();
		assertThat(RegrasGamificacao.xpSequencia(2)).isEqualTo(5);
		assertThat(RegrasGamificacao.xpSequencia(5)).isEqualTo(20);
		assertThat(RegrasGamificacao.xpSequencia(10)).isEqualTo(45);
		assertThat(RegrasGamificacao.xpSequencia(11)).isEqualTo(50);
		assertThat(RegrasGamificacao.xpSequencia(30)).isEqualTo(50);
	}

	@Test
	void nivelSegueCemVezesNElevadoA1Virgula5() {
		assertThat(RegrasGamificacao.xpParaNivel(2)).isEqualTo(283);
		assertThat(RegrasGamificacao.xpParaNivel(4)).isEqualTo(800);
		assertThat(RegrasGamificacao.nivel(0)).isEqualTo(1);
		assertThat(RegrasGamificacao.nivel(282)).isEqualTo(1);
		assertThat(RegrasGamificacao.nivel(283)).isEqualTo(2);
		assertThat(RegrasGamificacao.nivel(799)).isEqualTo(3);
		assertThat(RegrasGamificacao.nivel(800)).isEqualTo(4);
		assertThat(RegrasGamificacao.nivel(100_000)).isEqualTo(100);
	}

	@Test
	void nivelUmComecaEmZeroEOsDemaisNoLimiar() {
		assertThat(RegrasGamificacao.xpInicioNivel(1)).isZero();
		assertThat(RegrasGamificacao.xpInicioNivel(3)).isEqualTo(RegrasGamificacao.xpParaNivel(3));
	}

	@Test
	void semTreinosNaoHaStreak() {
		assertThat(RegrasGamificacao.streak(List.of(), D)).isEqualTo(new RegrasGamificacao.Streak(0, 0, 0, false));
	}

	@Test
	void diasSeguidosFormamUmaSequencia() {
		var s = RegrasGamificacao.streak(List.of(D, D.plusDays(1), D.plusDays(2)), D.plusDays(2));
		assertThat(s).isEqualTo(new RegrasGamificacao.Streak(3, 3, 0, false));
	}

	@Test
	void doisDiasDeFolgaAindaMantemASequencia() {
		var s = RegrasGamificacao.streak(List.of(D, D.plusDays(3)), D.plusDays(3));
		assertThat(s).isEqualTo(new RegrasGamificacao.Streak(2, 2, 0, false));
	}

	@Test
	void tresDiasDeFolgaQuebramASequencia() {
		var s = RegrasGamificacao.streak(List.of(D, D.plusDays(1), D.plusDays(5)), D.plusDays(5));
		assertThat(s).isEqualTo(new RegrasGamificacao.Streak(1, 2, 0, false));
	}

	@Test
	void sequenciaAtualMorreQuandoOUltimoTreinoPassouDaTolerancia() {
		var treinos = List.of(D, D.plusDays(1));
		assertThat(RegrasGamificacao.streak(treinos, D.plusDays(4)).atual()).isEqualTo(2);
		assertThat(RegrasGamificacao.streak(treinos, D.plusDays(5)).atual()).isZero();
		assertThat(RegrasGamificacao.streak(treinos, D.plusDays(5)).melhor()).isEqualTo(2);
	}

	@Test
	void diasRepetidosContamUmaVez() {
		assertThat(RegrasGamificacao.streak(List.of(D, D, D), D)).isEqualTo(new RegrasGamificacao.Streak(1, 1, 0, false));
	}

	private static List<LocalDate> seguidos(LocalDate inicio, int n) {
		return inicio.datesUntil(inicio.plusDays(n)).toList();
	}

	private static List<LocalDate> juntos(List<LocalDate> a, List<LocalDate> b) {
		return java.util.stream.Stream.concat(a.stream(), b.stream()).toList();
	}

	private static int congelamentos(List<LocalDate> treinos) {
		return RegrasGamificacao.streak(treinos, treinos.getLast()).congelamentos();
	}

	@Test
	void congelamentoChegaNoSetimoENoVigesimoPrimeiroDia() {
		assertThat(congelamentos(seguidos(D, 6))).isZero();
		assertThat(congelamentos(seguidos(D, 7))).isEqualTo(1);
		assertThat(congelamentos(seguidos(D, 20))).isEqualTo(1);
		assertThat(congelamentos(seguidos(D, 21))).isEqualTo(2);
	}

	@Test
	void guardaNoMaximoDoisCongelamentos() {
		assertThat(congelamentos(seguidos(D, 60))).isEqualTo(2);
	}

	@Test
	void congelamentoEUsadoSozinhoDepoisDaFolga() {
		var treinos = seguidos(D, 7);
		var ultimo = treinos.getLast();
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(3))).isEqualTo(new RegrasGamificacao.Streak(7, 7, 1, false));
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(4))).isEqualTo(new RegrasGamificacao.Streak(7, 7, 0, true));
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(5))).isEqualTo(new RegrasGamificacao.Streak(7, 7, 0, true));
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(6))).isEqualTo(new RegrasGamificacao.Streak(0, 7, 0, false));
	}

	@Test
	void treinarNumDiaCongeladoSomaNaSequenciaEGastaOCongelamento() {
		var treinos = seguidos(D, 7);
		var dia = treinos.getLast().plusDays(4);
		assertThat(RegrasGamificacao.streak(juntos(treinos, List.of(dia)), dia)).isEqualTo(new RegrasGamificacao.Streak(8, 8, 0, false));
	}

	@Test
	void doisCongelamentosSeguidos() {
		var treinos = seguidos(D, 21);
		var ultimo = treinos.getLast();
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(5))).isEqualTo(new RegrasGamificacao.Streak(21, 21, 1, true));
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(7))).isEqualTo(new RegrasGamificacao.Streak(21, 21, 0, true));
		assertThat(RegrasGamificacao.streak(treinos, ultimo.plusDays(8)).atual()).isZero();
		var volta = ultimo.plusDays(7);
		assertThat(RegrasGamificacao.streak(juntos(treinos, List.of(volta)), volta)).isEqualTo(new RegrasGamificacao.Streak(22, 22, 0, false));
	}

	@Test
	void progressoRecomecaDepoisDoUso() {
		var antes = seguidos(D, 21);
		var depois = antes.getLast().plusDays(4);
		assertThat(congelamentos(juntos(antes, seguidos(depois, 13)))).isEqualTo(1);
		assertThat(congelamentos(juntos(antes, seguidos(depois, 14)))).isEqualTo(2);
		var semana = seguidos(D, 7);
		var volta = semana.getLast().plusDays(4);
		assertThat(congelamentos(juntos(semana, seguidos(volta, 6)))).isZero();
		assertThat(congelamentos(juntos(semana, seguidos(volta, 7)))).isEqualTo(1);
	}

	@Test
	void quebraSemCongelamentoSuficienteZeraSequenciaEProgresso() {
		var semana = seguidos(D, 7);
		var volta = semana.getLast().plusDays(6);
		var depois = juntos(semana, seguidos(volta, 6));
		assertThat(RegrasGamificacao.streak(depois, depois.getLast())).isEqualTo(new RegrasGamificacao.Streak(6, 7, 0, false));
		assertThat(congelamentos(juntos(semana, seguidos(volta, 7)))).isEqualTo(1);
	}

	@Test
	void semanasFirmesContamSemanasSeguidasCom3Treinos() {
		LocalDate seg = LocalDate.of(2026, 10, 5);
		var tresPorSemana = List.of(seg, seg.plusDays(2), seg.plusDays(6),
				seg.plusWeeks(1), seg.plusWeeks(1).plusDays(1), seg.plusWeeks(1).plusDays(3));
		assertThat(RegrasGamificacao.melhorSemanasFirmes(tresPorSemana)).isEqualTo(2);
		assertThat(RegrasGamificacao.melhorSemanasFirmes(List.of(seg, seg, seg, seg.plusDays(1)))).isZero();
		assertThat(RegrasGamificacao.melhorSemanasFirmes(List.of())).isZero();
	}

	@Test
	void semanaFracaNoMeioQuebraAsSemanasFirmes() {
		LocalDate seg = LocalDate.of(2026, 10, 5);
		var dias = new java.util.ArrayList<LocalDate>();
		for (int semana : new int[] { 0, 2, 3, 4 }) {
			for (int d = 0; d < 3; d++) {
				dias.add(seg.plusWeeks(semana).plusDays(d));
			}
		}
		dias.add(seg.plusWeeks(1));
		assertThat(RegrasGamificacao.melhorSemanasFirmes(dias)).isEqualTo(3);
	}

	@Test
	void deVoltaExige14DiasSemTreinoEntreDoisTreinos() {
		assertThat(RegrasGamificacao.voltouAposPausa(List.of(D, D.plusDays(15)))).isTrue();
		assertThat(RegrasGamificacao.voltouAposPausa(List.of(D, D.plusDays(14)))).isFalse();
		assertThat(RegrasGamificacao.voltouAposPausa(List.of(D))).isFalse();
	}
}
