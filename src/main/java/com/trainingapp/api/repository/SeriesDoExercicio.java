package com.trainingapp.api.repository;

import com.trainingapp.api.model.enums.GrupoMuscular;

import java.time.Instant;
import java.util.UUID;

/** Séries concluídas de um exercício em treinos concluídos (drop-set conta uma) e o fim do último desses treinos. */
public record SeriesDoExercicio(UUID exercicioId, String nome, GrupoMuscular grupo, Long series, Instant ultimoTreino) {
}
