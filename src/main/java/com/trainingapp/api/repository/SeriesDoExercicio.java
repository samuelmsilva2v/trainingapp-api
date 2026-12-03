package com.trainingapp.api.repository;

import com.trainingapp.api.model.enums.GrupoMuscular;

import java.time.Instant;
import java.util.UUID;

/** Series concluidas de um exercicio em treinos concluidos (drop-set conta uma) e o fim do ultimo desses treinos. */
public record SeriesDoExercicio(UUID exercicioId, String nome, GrupoMuscular grupo, Long series, Instant ultimoTreino) {
}
