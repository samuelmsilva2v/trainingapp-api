package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.enums.EstadoSessao;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.model.Sessao;
import com.trainingapp.api.service.GamificacaoService;
import com.trainingapp.api.service.ImagemExercicioService;
import com.trainingapp.api.model.enums.TipoSerie;
import com.trainingapp.api.domain.Blocos;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Sessão de treino com as séries e o XP; em andamento, o XP é uma prévia do que seria creditado agora")
public record SessaoResponse(
		UUID id,
		@Schema(description = "Plano de origem, sem vínculo: pode não existir mais")
		UUID planoId,
		@Schema(description = "Nome do plano no início do treino")
		String planoNome,
		@Schema(description = "Nome do dia no início do treino")
		String diaNome,
		@Schema(description = "Posição do dia na rotação, a partir de 0")
		int diaOrdem,
		EstadoSessao estado,
		Instant iniciadaEm,
		@Schema(description = "Fim do treino; nulo em andamento")
		Instant finalizadaEm,
		@Schema(description = "Momento da versão salva, usado para recusar escritas mais antigas")
		Instant atualizadoEm,
		List<ExercicioResponse> exercicios,
		@Schema(description = "XP total do treino: soma das parcelas abaixo")
		int xpGanho,
		@Schema(description = "XP das séries concluídas, pelo tier de cada exercício")
		int xpSeries,
		@Schema(description = "XP das séries que superaram o último treino do exercício")
		int xpProgresso,
		int xpRecordes,
		@Schema(description = "Bônus de sequência de dias")
		int xpStreak,
		int xpConquistas,
		int xpDesafios,
		@Schema(description = "Ids dos exercícios que bateram recorde")
		List<UUID> recordes,
		@Schema(description = "Conquistas desbloqueadas neste treino")
		List<GamificacaoService.ConquistaGanha> conquistas,
		@Schema(description = "Desafios cumpridos neste treino")
		List<GamificacaoService.DesafioGanho> desafios) {

	@Schema(name = "SessaoExercicioResponse", description = "Exercício da sessão, com a meta copiada do plano")
	public record ExercicioResponse(
			@Schema(description = "Id gerado no cliente")
			UUID id,
			UUID exercicioId,
			String nome,
			GrupoMuscular grupoMuscular,
			@Schema(description = "Até 2 grupos que o exercício também trabalha, do que mais trabalha ao que menos")
			List<SecundarioResponse> secundarios,
			Equipamento equipamento,
			@Schema(description = "Demanda física de 1 a 3 estrelas; define o XP base de cada série", minimum = "1", maximum = "3")
			int tier,
			@Schema(description = "URLs das fotos de posição inicial e final; vazia para exercício próprio")
			List<String> imagens,
			@Schema(description = "Posição na sessão, a partir de 0")
			int ordem,
			int metaSeries,
			int metaRepsMin,
			int metaRepsMax,
			@Schema(description = "Carga alvo em kg; nula = sem alvo")
			BigDecimal metaCarga,
			@Schema(description = "Descanso entre séries, em segundos")
			Integer metaDescansoSegundos,
			@Schema(description = "Etapas de drop-set além da primeira, em cada série")
			int metaDrops,
			@Schema(description = "Posição do item no dia do plano de onde veio; nulo = adicionado durante o treino")
			Integer posicaoPlano,
			@Schema(description = "Séries na ordem; cada drop vem logo depois da série normal a que pertence")
			List<SerieResponse> series,
			@Schema(description = "XP que este exercício rendeu")
			int xp) {
	}

	@Schema(name = "SessaoSerieResponse", description = "Série ou etapa de drop-set")
	public record SerieResponse(UUID id,
			@Schema(description = "Posição no exercício, a partir de 0")
			int ordem,
			Integer reps,
			@Schema(description = "Carga em kg")
			BigDecimal carga,
			boolean concluida,
			TipoSerie tipo) {
	}

	public static SessaoResponse de(Sessao s, GamificacaoService.Ganho ganho, java.util.Map<UUID, Blocos.Xp> xp,
			ImagemExercicioService imagens) {
		return new SessaoResponse(s.getId(), s.getPlanoId(), s.getPlanoNome(), s.getDiaNome(), s.getDiaOrdem(),
				s.getEstado(), s.getIniciadaEm(), s.getFinalizadaEm(), s.getAtualizadoEm(),
				s.getExercicios().stream()
						.map(e -> new ExercicioResponse(e.getId(), e.getExercicio().getId(), e.getNome(),
								e.getExercicio().getGrupoMuscular(), SecundarioResponse.de(e.getExercicio().getSecundarios()), e.getExercicio().getEquipamento(), e.getExercicio().getTier(), imagens.urls(e.getExercicio()), e.getOrdem(),
								e.getMetaSeries(), e.getMetaRepsMin(), e.getMetaRepsMax(), e.getMetaCarga(),
								e.getMetaDescansoSegundos(), e.getMetaDrops(), e.getPosicaoPlano(),
								e.getSeries().stream()
										.map(r -> new SerieResponse(r.getId(), r.getOrdem(), r.getReps(), r.getCarga(),
												r.isConcluida(), r.getTipo()))
										.toList(),
								xp.getOrDefault(e.getId(), Blocos.Xp.NENHUM).total()))
						.toList(),
				ganho.xp(), ganho.xpSeries(), ganho.xpProgresso(), ganho.xpRecordes(), ganho.xpStreak(), ganho.xpConquistas(), ganho.xpDesafios(),
				ganho.recordes(), ganho.conquistas(), ganho.desafios());
	}
}
