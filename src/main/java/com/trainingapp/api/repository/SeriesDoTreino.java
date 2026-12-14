package com.trainingapp.api.repository;

import com.trainingapp.api.model.enums.Equipamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Series normais concluidas de um exercicio num treino concluido, com a maior carga e as mais reps delas. */
public record SeriesDoTreino(UUID exercicioId, Equipamento equipamento, Instant finalizadaEm, Long series, BigDecimal maiorCarga,
		Integer maisReps) {
}
