package com.trainingapp.api.domain;

import com.trainingapp.api.model.enums.GrupoMuscular;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

/** Busca por palavras em qualquer ordem, sem acento nem caixa, que também entende o grupo muscular e apelidos de academia. */
public final class BuscaExercicio {

	private static final Set<String> LIGACOES = Set.of("a", "o", "e", "de", "do", "da", "com", "em", "no", "na", "para");

	/** Como as pessoas chamam → começo das palavras usadas no nome ou no grupo do catálogo (tudo sem acento, no singular). */
	private static final Map<String, List<String>> APELIDOS = Map.ofEntries(
			Map.entry("avanco", List.of("afundo", "passada")),
			Map.entry("afundo", List.of("passada")),
			Map.entry("passada", List.of("afundo")),
			Map.entry("voador", List.of("peck")),
			Map.entry("peitoral", List.of("peito")),
			Map.entry("fly", List.of("crucifixo")),
			Map.entry("mergulho", List.of("paralelas")),
			Map.entry("pulley", List.of("puxada", "polia")),
			Map.entry("polia", List.of("pulley", "puxada", "pulldown")),
			Map.entry("cabo", List.of("polia", "pulley", "puxada", "pulldown")),
			Map.entry("puxador", List.of("puxada")),
			Map.entry("graviton", List.of("assistida")),
			Map.entry("haltere", List.of("halter")),
			Map.entry("quadril", List.of("pelvica")),
			Map.entry("hiperextensao", List.of("lombar")),
			Map.entry("gemeo", List.of("panturrilha")),
			Map.entry("batata", List.of("panturrilha")),
			Map.entry("core", List.of("abdomen")),
			Map.entry("braco", List.of("biceps", "triceps")),
			Map.entry("perna", List.of("quadriceps", "posteriores", "gluteos", "adutores", "abdutores", "panturrilha")),
			Map.entry("squat", List.of("agachamento")),
			Map.entry("bench", List.of("supino")),
			Map.entry("deadlift", List.of("terra")),
			Map.entry("row", List.of("remada")),
			Map.entry("curl", List.of("rosca")));

	private BuscaExercicio() {
	}

	/** Quanto menor, mais relevante; vazio quando falta alguma palavra da busca. Busca em branco aceita todos. */
	public static OptionalInt relevancia(String busca, String nome, GrupoMuscular grupo) {
		List<String> termos = palavras(busca);
		if (termos.isEmpty()) {
			return OptionalInt.of(0);
		}
		List<String> texto = palavras(nome + " " + grupo.name());
		int custo = 0;
		for (int i = 0; i < termos.size(); i++) {
			String termo = termos.get(i);
			// A última ainda pode estar sendo digitada ("de" de "desenvolvimento").
			if (i < termos.size() - 1 && LIGACOES.contains(termo)) {
				continue;
			}
			if (formas(termo).anyMatch(f -> comeca(texto, f))) {
				continue;
			}
			if (formas(termo).flatMap(f -> APELIDOS.getOrDefault(f, List.of()).stream()).noneMatch(a -> comeca(texto, a))) {
				return OptionalInt.empty();
			}
			custo += 2;
		}
		boolean abreONome = formas(termos.getFirst()).anyMatch(texto.getFirst()::startsWith);
		return OptionalInt.of(custo + (abreONome ? 0 : 1));
	}

	private static boolean comeca(List<String> texto, String prefixo) {
		return texto.stream().anyMatch(p -> p.startsWith(prefixo));
	}

	/** O termo e o singular provável: "halteres" acha "halter", "braços" acha "braço". */
	private static Stream<String> formas(String termo) {
		if (termo.length() > 4 && termo.endsWith("es")) {
			return Stream.of(termo, termo.substring(0, termo.length() - 1), termo.substring(0, termo.length() - 2));
		}
		return termo.length() > 3 && termo.endsWith("s") ? Stream.of(termo, termo.substring(0, termo.length() - 1)) : Stream.of(termo);
	}

	private static List<String> palavras(String texto) {
		String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
		return Stream.of(semAcento.split("[^\\p{L}\\p{N}]+")).filter(p -> !p.isEmpty()).toList();
	}
}
