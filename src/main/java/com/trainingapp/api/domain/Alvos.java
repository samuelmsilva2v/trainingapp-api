package com.trainingapp.api.domain;

import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.TipoSerie;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Dupla progressão da carga alvo (2026-12-14): o alvo sobe ao concluir o treino, sempre para um múltiplo de 5 kg.
 * Todas as séries no máximo da faixa com o alvo ou mais: próximo múltiplo de 5 acima da menor carga (20 → 25, 22,5 → 25).
 * Todas com carga acima do alvo e o mínimo da faixa: a menor carga arredondada para cima ao múltiplo de 5 (22,5 → 25).
 * Só séries normais contam (no drop-set, a 1a etapa e a da carga alvo); peso corporal não tem alvo.
 */
public final class Alvos {

	private static final BigDecimal PASSO = BigDecimal.valueOf(5);

	private Alvos() {
	}

	/** O novo alvo do exercício, ou null quando não muda. */
	public static BigDecimal novo(ExercicioSessao ex) {
		BigDecimal alvo = ex.getMetaCarga();
		if (alvo == null || ex.getExercicio().getEquipamento() == Equipamento.PESO_CORPORAL) {
			return null;
		}
		List<SerieSessao> feitas = ex.getSeries().stream()
				.filter(s -> s.getTipo() == TipoSerie.NORMAL && s.isConcluida()).toList();
		if (feitas.isEmpty() || feitas.size() < ex.getMetaSeries()
				|| feitas.stream().anyMatch(s -> s.getCarga() == null || s.getReps() == null)) {
			return null;
		}
		BigDecimal menor = feitas.stream().map(SerieSessao::getCarga).min(BigDecimal::compareTo).orElseThrow();
		int reps = feitas.stream().mapToInt(SerieSessao::getReps).min().orElseThrow();

		BigDecimal novo = null;
		if (menor.compareTo(alvo) >= 0 && reps >= ex.getMetaRepsMax()) {
			novo = menor.divide(PASSO, 0, RoundingMode.FLOOR).add(BigDecimal.ONE).multiply(PASSO);
		}
		else if (menor.compareTo(alvo) > 0 && reps >= ex.getMetaRepsMin()) {
			novo = menor.divide(PASSO, 0, RoundingMode.CEILING).multiply(PASSO);
		}
		return novo != null && novo.compareTo(alvo) > 0 ? novo.setScale(2) : null;
	}
}
