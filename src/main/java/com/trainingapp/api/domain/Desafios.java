package com.trainingapp.api.domain;

import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.Sessao;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.model.enums.TipoSerie;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Desafios semanais: a cada semana o usuário recebe um sorteado de cada dificuldade. */
public final class Desafios {

	private Desafios() {
	}

	public enum Medida {
		TREINOS, DIAS_SEGUIDOS, SERIES, GRUPOS, TREINOS_COM_PROGRESSO, TONELADAS, TREINOS_COM_PERNAS, EXERCICIOS_NOVOS,
		MINUTOS, TREINOS_COMPLETOS, FIM_DE_SEMANA, RECORDES, MAIOR_TREINO_SERIES, MAIOR_TREINO_MINUTOS;

		/** Medidas parecidas (tempo, séries) são da mesma família e não saem juntas na semana. */
		Medida familia() {
			return switch (this) {
				case MAIOR_TREINO_MINUTOS -> MINUTOS;
				case MAIOR_TREINO_SERIES -> SERIES;
				default -> this;
			};
		}
	}

	public record Desafio(String codigo, String nome, int dificuldade, Medida medida, int meta, String unidade) {

		public int xp() {
			return XP[dificuldade];
		}
	}

	private static final int[] XP = {0, 20, 35, 60};

	private static Desafio d(String codigo, String nome, int dificuldade, Medida medida, int meta) {
		return new Desafio(codigo, nome, dificuldade, medida, meta, null);
	}

	private static Desafio d(String codigo, String nome, int dificuldade, Medida medida, int meta, String unidade) {
		return new Desafio(codigo, nome, dificuldade, medida, meta, unidade);
	}

	// Os códigos são gravados no xp_event: não renomear. TRES_TREINOS, UM_RECORDE e DOIS_DIAS_SEGUIDOS são os da V7.
	public static final List<Desafio> TODOS = List.of(
			d("TRES_TREINOS", "3 treinos na semana", 1, Medida.TREINOS, 3),
			d("DOIS_DIAS_SEGUIDOS", "Treinar 2 dias seguidos", 1, Medida.DIAS_SEGUIDOS, 2),
			d("SERIES_30", "Concluir 30 séries", 1, Medida.SERIES, 30),
			d("GRUPOS_3", "Treinar 3 grupos diferentes", 1, Medida.GRUPOS, 3),
			d("PROGRESSO_1", "Superar o treino anterior em 1 treino", 1, Medida.TREINOS_COM_PROGRESSO, 1),
			d("TONELADAS_5", "Levantar 5 t na semana", 1, Medida.TONELADAS, 5, "t"),
			d("PERNAS_1", "Treinar pernas", 1, Medida.TREINOS_COM_PERNAS, 1),
			d("EXERCICIO_NOVO", "Fazer 1 exercício que você nunca fez", 1, Medida.EXERCICIOS_NOVOS, 1),
			d("HORAS_3", "Somar 3 h de treino na semana", 1, Medida.MINUTOS, 180, "min"),
			d("COMPLETO_1", "Completar 1 treino inteiro", 1, Medida.TREINOS_COMPLETOS, 1),

			d("QUATRO_TREINOS", "4 treinos na semana", 2, Medida.TREINOS, 4),
			d("FIM_DE_SEMANA", "Treinar sábado ou domingo", 2, Medida.FIM_DE_SEMANA, 1),
			d("SERIES_60", "Concluir 60 séries", 2, Medida.SERIES, 60),
			d("GRUPOS_5", "Treinar 5 grupos diferentes", 2, Medida.GRUPOS, 5),
			d("PROGRESSO_2", "Superar o treino anterior em 2 treinos", 2, Medida.TREINOS_COM_PROGRESSO, 2),
			d("TONELADAS_10", "Levantar 10 t na semana", 2, Medida.TONELADAS, 10, "t"),
			d("PERNAS_2", "Treinar pernas em 2 treinos", 2, Medida.TREINOS_COM_PERNAS, 2),
			d("UM_RECORDE", "Bater 1 recorde", 2, Medida.RECORDES, 1),
			d("TREINO_25_SERIES", "Fazer um treino de no mínimo 25 séries", 2, Medida.MAIOR_TREINO_SERIES, 25),
			d("HORAS_4", "Somar 4 h de treino na semana", 2, Medida.MINUTOS, 240, "min"),
			d("COMPLETOS_3", "Completar 3 treinos inteiros", 2, Medida.TREINOS_COMPLETOS, 3),

			d("CINCO_TREINOS", "5 treinos na semana", 3, Medida.TREINOS, 5),
			d("TRES_DIAS_SEGUIDOS", "Treinar 3 dias seguidos", 3, Medida.DIAS_SEGUIDOS, 3),
			d("SERIES_80", "Concluir 80 séries", 3, Medida.SERIES, 80),
			d("GRUPOS_6", "Treinar os 6 grupos", 3, Medida.GRUPOS, 6),
			d("PROGRESSO_3", "Superar o treino anterior em 3 treinos", 3, Medida.TREINOS_COM_PROGRESSO, 3),
			d("TONELADAS_25", "Levantar 25 t na semana", 3, Medida.TONELADAS, 25, "t"),
			d("PERNAS_3", "Treinar pernas em 3 treinos", 3, Medida.TREINOS_COM_PERNAS, 3),
			d("TRES_RECORDES", "Bater 3 recordes", 3, Medida.RECORDES, 3),
			d("TREINO_1H", "Fazer um treino de no mínimo 1 h", 3, Medida.MAIOR_TREINO_MINUTOS, 60, "min"),
			d("COMPLETOS_5", "Completar 5 treinos inteiros", 3, Medida.TREINOS_COMPLETOS, 5));

	private static final Set<GrupoMuscular> PERNAS = Set.of(GrupoMuscular.QUADRICEPS, GrupoMuscular.POSTERIORES, GrupoMuscular.GLUTEOS);
	private static final LocalDate EPOCA = LocalDate.of(2024, 1, 1);

	/** Um treino válido da semana, resumido para os desafios. */
	public record Treino(int series, Set<String> macrogrupos, boolean pernas, BigDecimal volumeKg, long minutos, boolean completo) {

		/** {@code fim} é o fim do treino (o da sessão ainda não gravado, na prévia). */
		public static Treino de(Sessao s, Instant fim) {
			int series = 0;
			boolean completo = !s.getExercicios().isEmpty();
			boolean pernas = false;
			Set<String> macros = new HashSet<>();
			BigDecimal volume = BigDecimal.ZERO;
			for (ExercicioSessao e : s.getExercicios()) {
				int feitos = Blocos.concluidos(e.getSeries());
				series += feitos;
				completo &= feitos >= e.getMetaSeries();
				if (feitos > 0) {
					GrupoMuscular grupo = e.getExercicio().getGrupoMuscular();
					pernas |= PERNAS.contains(grupo);
					String macro = HistoricoTreinos.macrogrupo(grupo);
					if (macro != null) {
						macros.add(macro);
					}
				}
				if (!e.getExercicio().isPesoCorporal()) {
					for (SerieSessao r : e.getSeries()) {
						if (r.isConcluida() && r.getCarga() != null && r.getReps() != null) {
							volume = volume.add(r.getCarga().multiply(BigDecimal.valueOf(r.getReps())));
						}
					}
				}
			}
			long minutos = s.getIniciadaEm() == null ? 0 : Math.max(0, Duration.between(s.getIniciadaEm(), fim).toMinutes());
			return new Treino(series, macros, pernas, volume, minutos, completo);
		}
	}

	/** Tudo o que os desafios medem numa semana; {@code dias} pode ter dias de outras semanas. */
	public record Semana(Set<LocalDate> dias, int recordes, int treinosComProgresso, int exerciciosNovos, Collection<Treino> treinos) {
	}

	/**
	 * Os três desafios da semana do usuário, um de cada dificuldade, sempre os mesmos para a mesma semana. Cada dificuldade tira de
	 * um saco embaralhado (todos saem antes de repetir), sem repetir o da semana anterior nem a família de outro da mesma semana.
	 * Nada é gravado: a semana é refeita simulando desde a EPOCA (algumas centenas de passos).
	 */
	public static List<Desafio> sortear(UUID usuario, LocalDate dia) {
		long alvo = Math.max(0, ChronoUnit.WEEKS.between(EPOCA, primeiroDiaSemana(dia)));
		long semente = usuario.getMostSignificantBits() ^ usuario.getLeastSignificantBits();
		List<List<Desafio>> sacos = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		int[] ciclos = new int[3];
		List<Desafio> anterior = List.of();
		for (long semana = 0; semana <= alvo; semana++) {
			List<Desafio> escolhidos = new ArrayList<>();
			for (int n = 0; n < 3; n++) {
				Desafio passado = anterior.isEmpty() ? null : anterior.get(n);
				List<Desafio> saco = sacos.get(n);
				Desafio d = null;
				while (d == null) {
					for (Desafio c : saco) {
						if (!c.equals(passado) && escolhidos.stream().noneMatch(e -> e.medida().familia() == c.medida().familia())) {
							d = c;
							break;
						}
					}
					if (d == null) {
						int dificuldade = n + 1;
						List<Desafio> novo = new ArrayList<>(TODOS.stream().filter(x -> x.dificuldade() == dificuldade).toList());
						Collections.shuffle(novo, new Random((semente + dificuldade) * 1_000_003L + ciclos[n]++));
						saco.addAll(novo);
					}
				}
				saco.remove(d);
				escolhidos.add(d);
			}
			anterior = escolhidos;
		}
		return anterior;
	}

	public static LocalDate primeiroDiaSemana(LocalDate dia) {
		return dia.with(DayOfWeek.MONDAY);
	}

	public static LocalDate ultimoDiaSemana(LocalDate dia) {
		return dia.with(DayOfWeek.SUNDAY);
	}

	public static boolean pertenceSemana(LocalDate data, LocalDate dia) {
		return !data.isBefore(primeiroDiaSemana(dia)) && !data.isAfter(ultimoDiaSemana(dia));
	}

	public static String codigo(Desafio d, LocalDate dia) {
		return "%s:%d-W%02d".formatted(d.codigo(), dia.get(IsoFields.WEEK_BASED_YEAR), dia.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
	}

	public static Desafio porCodigo(String codigoDoEvento) {
		String base = codigoDoEvento.split(":")[0];
		return TODOS.stream().filter(d -> d.codigo().equals(base)).findFirst().orElse(null);
	}

	public static int progresso(Desafio d, Semana s, LocalDate dia) {
		Collection<Treino> t = s.treinos();
		int valor = switch (d.medida()) {
			case TREINOS -> (int) s.dias().stream().filter(x -> pertenceSemana(x, dia)).count();
			case DIAS_SEGUIDOS -> maiorSequenciaSemana(s.dias(), dia);
			case FIM_DE_SEMANA -> (int) s.dias().stream()
					.filter(x -> pertenceSemana(x, dia) && (x.getDayOfWeek() == DayOfWeek.SATURDAY || x.getDayOfWeek() == DayOfWeek.SUNDAY)).count();
			case RECORDES -> s.recordes();
			case TREINOS_COM_PROGRESSO -> s.treinosComProgresso();
			case EXERCICIOS_NOVOS -> s.exerciciosNovos();
			case SERIES -> t.stream().mapToInt(Treino::series).sum();
			case MAIOR_TREINO_SERIES -> t.stream().mapToInt(Treino::series).max().orElse(0);
			case GRUPOS -> (int) t.stream().flatMap(x -> x.macrogrupos().stream()).distinct().count();
			case TREINOS_COM_PERNAS -> (int) t.stream().filter(Treino::pernas).count();
			case TREINOS_COMPLETOS -> (int) t.stream().filter(Treino::completo).count();
			case TONELADAS -> t.stream().map(Treino::volumeKg).reduce(BigDecimal.ZERO, BigDecimal::add)
					.divideToIntegralValue(BigDecimal.valueOf(1000)).intValue();
			case MINUTOS -> (int) t.stream().mapToLong(Treino::minutos).sum();
			case MAIOR_TREINO_MINUTOS -> (int) t.stream().mapToLong(Treino::minutos).max().orElse(0);
		};
		return Math.max(0, Math.min(valor, d.meta()));
	}

	private static int maiorSequenciaSemana(Set<LocalDate> diasDeTreino, LocalDate dia) {
		int melhor = 0;
		int corrente = 0;
		for (LocalDate d = primeiroDiaSemana(dia); !d.isAfter(ultimoDiaSemana(dia)); d = d.plusDays(1)) {
			corrente = diasDeTreino.contains(d) ? corrente + 1 : 0;
			melhor = Math.max(melhor, corrente);
		}
		return melhor;
	}
}
