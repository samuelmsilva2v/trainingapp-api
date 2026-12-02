package com.trainingapp.api.service;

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

	public static List<List<SerieSessao>> de(List<SerieSessao> series) {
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
		return (int) de(series).stream().filter(b -> b.getFirst().isConcluida()).count();
	}

	/** XP das series e do progresso de um exercicio do treino. */
	public record Xp(int series, int progresso) {

		public static final Xp NENHUM = new Xp(0, 0);

		public int total() {
			return series + progresso;
		}
	}

	/**
	 * XP de cada exercicio do treino (chave: id do exercicio da sessao), na ordem de execucao, porque os tetos de series
	 * contam o treino todo. {@code anterior} da as series do ultimo treino do exercicio (vazio sem historico).
	 */
	public static Map<UUID, Xp> xpDaSessao(List<ExercicioSessao> exercicios, Function<ExercicioSessao, List<SerieSessao>> anterior) {
		Map<UUID, Xp> xp = new LinkedHashMap<>();
		int noTreino = 0;
		for (ExercicioSessao exercicio : exercicios) {
			int tier = exercicio.getExercicio().getTier();
			boolean pesoCorporal = exercicio.getExercicio().isPesoCorporal();
			List<SerieSessao> antes = null;
			int noExercicio = 0;
			int series = 0;
			int progresso = 0;
			List<List<SerieSessao>> blocos = de(exercicio.getSeries());
			for (int i = 0; i < blocos.size(); i++) {
				SerieSessao principal = blocos.get(i).getFirst();
				if (!principal.isConcluida() || reps(principal) < 1) {
					continue;
				}
				int drops = (int) blocos.get(i).stream().skip(1).filter(s -> s.isConcluida() && reps(s) >= 1).count();
				double fator = Regras.fatorDosTetos(++noExercicio, ++noTreino);
				series += Regras.xpDoBloco(tier, drops, fator);
				if (antes == null) {
					antes = principais(anterior.apply(exercicio));
				}
				if (i < antes.size()) {
					SerieSessao a = antes.get(i);
					if (Regras.progrediu(principal.getCarga(), reps(principal), a.getCarga(), reps(a), pesoCorporal)) {
						progresso += Regras.xpDoProgresso(tier, fator);
					}
				}
			}
			xp.put(exercicio.getId(), new Xp(series, progresso));
		}
		return xp;
	}

	/** Series normais concluidas do treino anterior, na ordem: a i-esima e "a mesma serie" do i-esimo bloco de agora. */
	private static List<SerieSessao> principais(List<SerieSessao> series) {
		return de(series).stream().map(List::getFirst).filter(SerieSessao::isConcluida).toList();
	}

	private static int reps(SerieSessao s) {
		return s.getReps() == null ? 0 : s.getReps();
	}
}
