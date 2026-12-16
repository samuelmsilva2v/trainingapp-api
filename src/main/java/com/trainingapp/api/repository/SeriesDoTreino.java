package com.trainingapp.api.repository;

import com.trainingapp.api.model.enums.Equipamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Séries normais concluídas de um exercício num treino concluído, com a maior carga e as mais reps delas. */
public record SeriesDoTreino(UUID exercicioId, Equipamento equipamento, Instant finalizadaEm, Long series, BigDecimal maiorCarga,
		Integer maisReps) {
}
