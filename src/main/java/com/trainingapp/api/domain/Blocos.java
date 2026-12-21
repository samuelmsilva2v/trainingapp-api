package com.trainingapp.api.domain;

import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.enums.TipoSerie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public final class Blocos {

	public static final int MAX_DROPS = 3;

	private Blocos() {
	}

	public static List<List<SerieSessao>> agrupar(List<SerieSessao> series) {
		List<List<SerieSessao>> blocos = new ArrayList<>();
		for (SerieSessao s : series) {
			if (s.getTipo() == TipoSerie.DROP && !blocos.isEmpty()) {
				blocos.getLast().add(s);
			}
			else if (s.getTipo() != TipoSerie.DROP) {
				blocos.add(new ArrayList<>(List.of(s)));
			}
		}
		return blocos;
	}

	public static int concluidos(List<SerieSessao> series) {
		return (int) agrupar(series).stream().filter(b -> b.getFirst().isConcluida()).count();
	}

	/** XP das séries e do progresso de um exercício do treino. */
	public record Xp(int series, int progresso) {

		public static final Xp NENHUM = new Xp(0, 0);

		public int total() {
			return series + progresso;
		}
	}

	/**
	 * XP de cada exercício do treino (chave: id do exercício da sessão), na ordem de execução, porque os tetos de séries
	 * contam o treino todo. {@code anterior} da as séries do último treino do exercício (vazio sem histórico).
	 */
	public static Map<UUID, Xp> xpSessao(List<ExercicioSessao> exercicios, Function<ExercicioSessao, List<SerieSessao>> anterior) {
		Map<UUID, Xp> xp = new LinkedHashMap<>();
		int noTreino = 0;
		for (ExercicioSessao exercicio : exercicios) {
			int tier = exercicio.getExercicio().getTier();
			boolean pesoCorporal = exercicio.getExercicio().isPesoCorporal();
			List<SerieSessao> antes = null;
			int noExercicio = 0;
			int series = 0;
			int progresso = 0;
			List<List<SerieSessao>> blocos = agrupar(exercicio.getSeries());
			for (int i = 0; i < blocos.size(); i++) {
				SerieSessao principal = blocos.get(i).getFirst();
				if (!principal.isConcluida() || reps(principal) < 1) {
					continue;
				}
				int drops = (int) blocos.get(i).stream().skip(1).filter(s -> s.isConcluida() && reps(s) >= 1).count();
				double fator = RegrasGamificacao.fatorTetos(++noExercicio, ++noTreino);
				series += RegrasGamificacao.xpBloco(tier, drops, fator);
				if (antes == null) {
					antes = principais(anterior.apply(exercicio));
				}
				if (i < antes.size()) {
					SerieSessao a = antes.get(i);
					if (RegrasGamificacao.progrediu(principal.getCarga(), reps(principal), a.getCarga(), reps(a), pesoCorporal)) {
						progresso += RegrasGamificacao.xpProgresso(tier, fator);
					}
				}
			}
			xp.put(exercicio.getId(), new Xp(series, progresso));
		}
		return xp;
	}

	/** Séries normais concluídas do treino anterior, na ordem: a i-ésima e "a mesma série" do i-esimo bloco de agora. */
	private static List<SerieSessao> principais(List<SerieSessao> series) {
		return agrupar(series).stream().map(List::getFirst).filter(SerieSessao::isConcluida).toList();
	}

	private static int reps(SerieSessao s) {
		return s.getReps() == null ? 0 : s.getReps();
	}
}
