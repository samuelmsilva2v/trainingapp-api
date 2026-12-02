package com.trainingapp.api.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "EM_ANDAMENTO passa a CONCLUIDA (credita o XP e avança a rotação) ou ABANDONADA; encerrada não muda mais. "
		+ "No máximo uma em andamento por usuário.")
public enum EstadoSessao {
	EM_ANDAMENTO, CONCLUIDA, ABANDONADA
}
