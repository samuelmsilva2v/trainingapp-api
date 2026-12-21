package com.trainingapp.api.repository;

import java.time.Instant;
import java.util.UUID;

public record TreinoConta(UUID id, Instant finalizadoEm, UUID planoId, int diaOrdem) {
}
