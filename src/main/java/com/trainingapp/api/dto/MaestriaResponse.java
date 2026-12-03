package com.trainingapp.api.dto;

import com.trainingapp.api.domain.Maestria;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Nível por grupo muscular e selo por exercício, a partir das séries concluídas")
public record MaestriaResponse(
		@Schema(description = "Todos os grupos, na ordem do catálogo, mesmo os nunca treinados") List<Maestria.Grupo> grupos,
		@Schema(description = "Exercícios já feitos, do mais feito ao menos") List<Maestria.DoExercicio> exercicios) {
}
