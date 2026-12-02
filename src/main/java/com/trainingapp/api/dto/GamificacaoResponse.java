package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Resumo da gamificação do usuário, calculado no servidor a partir dos eventos de XP")
public record GamificacaoResponse(
		long xpTotal,
		@Schema(description = "Maior n com 100 × n^1,5 ≤ xpTotal; mínimo 1")
		int nivel,
		@Schema(description = "Título do nível")
		String titulo,
		@Schema(description = "XP total em que o nível atual começa")
		long xpInicioDoNivel,
		@Schema(description = "XP total em que o próximo nível começa")
		long xpProximoNivel,
		@Schema(description = "Dias de treino seguidos, com tolerância a folgas")
		int streakAtual,
		int melhorStreak,
		@Schema(description = "Congelamentos disponíveis, que seguram a sequência em dias sem treino")
		int congelamentos,
		@Schema(description = "A sequência atual só está viva porque consumiu congelamentos")
		boolean congelada,
		@Schema(description = "Dias com treino válido")
		int treinos,
		int recordes,
		boolean treinouHoje,
		List<ConquistaResponse> conquistas,
		@Schema(description = "Desafios da semana corrente")
		List<DesafioResponse> desafios,
		@Schema(description = "Último dia da semana dos desafios")
		LocalDate semanaTerminaEm) {
}
