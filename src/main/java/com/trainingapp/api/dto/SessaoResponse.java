package com.trainingapp.api.dto;

import com.trainingapp.api.model.Equipamento;
import com.trainingapp.api.model.EstadoSessao;
import com.trainingapp.api.model.GrupoMuscular;
import com.trainingapp.api.model.Sessao;
import com.trainingapp.api.service.GamificacaoService;
import com.trainingapp.api.service.ImagensExercicio;
import com.trainingapp.api.model.TipoSerie;
import com.trainingapp.api.service.Blocos;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SessaoResponse(
		UUID id,
		UUID planoId,
		String planoNome,
		String diaNome,
		int diaOrdem,
		EstadoSessao estado,
		Instant iniciadaEm,
		Instant finalizadaEm,
		Instant atualizadoEm,
		List<ExercicioResponse> exercicios,
		int xpGanho,
		int xpSeries,
		int xpProgresso,
		int xpRecordes,
		int xpStreak,
		int xpConquistas,
		int xpDesafios,
		List<UUID> recordes,
		List<GamificacaoService.ConquistaGanha> conquistas,
		List<GamificacaoService.DesafioGanho> desafios) {

	public record ExercicioResponse(
			UUID id,
			UUID exercicioId,
			String nome,
			GrupoMuscular grupoMuscular,
			Equipamento equipamento,
			int tier,
			List<String> imagens,
			int ordem,
			int metaSeries,
			int metaRepsMin,
			int metaRepsMax,
			BigDecimal metaCarga,
			Integer metaDescansoSegundos,
			int metaDrops,
			Integer posicaoPlano,
			List<SerieResponse> series,
			int xp) {
	}

	public record SerieResponse(UUID id, int ordem, Integer reps, BigDecimal carga, boolean concluida, TipoSerie tipo) {
	}

	public static SessaoResponse de(Sessao s, GamificacaoService.Ganho ganho, java.util.Map<UUID, Blocos.Xp> xp,
			ImagensExercicio imagens) {
		return new SessaoResponse(s.getId(), s.getPlanoId(), s.getPlanoNome(), s.getDiaNome(), s.getDiaOrdem(),
				s.getEstado(), s.getIniciadaEm(), s.getFinalizadaEm(), s.getAtualizadoEm(),
				s.getExercicios().stream()
						.map(e -> new ExercicioResponse(e.getId(), e.getExercicio().getId(), e.getNome(),
								e.getExercicio().getGrupoMuscular(), e.getExercicio().getEquipamento(), e.getExercicio().getTier(), imagens.de(e.getExercicio()), e.getOrdem(),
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
