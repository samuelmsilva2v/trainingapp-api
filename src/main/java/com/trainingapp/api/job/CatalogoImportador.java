package com.trainingapp.api.job;

import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.GrupoSecundario;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.repository.ExercicioRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
public class CatalogoImportador {

	static final String ARQUIVO = "catalogo/exercicios.json";

	static final Set<String> CATEGORIAS_OCULTAS = Set.of("cardio", "stretching", "plyometrics", "strongman");

	record ItemCatalogo(String slug, String nome, GrupoMuscular grupoMuscular, Equipamento equipamento, String categoria,
			int tier, String repetidoDe, Boolean oculto, List<Secundario> secundarios) {
	}

	record Secundario(GrupoMuscular grupo, BigDecimal peso) {
	}

	private final ExercicioRepository repository;
	private final JsonMapper jsonMapper;

	public CatalogoImportador(ExercicioRepository repository, JsonMapper jsonMapper) {
		this.repository = repository;
		this.jsonMapper = jsonMapper;
	}

	@Transactional
	public int importar() {
		List<ItemCatalogo> itens = ler();
		Map<String, Exercicio> existentes = repository.findBySlugIsNotNull().stream()
				.collect(Collectors.toMap(Exercicio::getSlug, Function.identity()));
		List<Exercicio> novos = new ArrayList<>();
		for (ItemCatalogo item : itens) {
			Exercicio exercicio = existentes.get(item.slug());
			if (exercicio == null) {
				exercicio = new Exercicio();
				novos.add(exercicio);
			}
			exercicio.setSlug(item.slug());
			exercicio.setNome(item.nome());
			exercicio.setGrupoMuscular(item.grupoMuscular());
			exercicio.setEquipamento(item.equipamento());
			// Categorias fora de séries x reps x kg, repetidos (tools/catalogo/repetidos.txt) e pouco usados (ocultos.txt).
			exercicio.setDisponivel(!CATEGORIAS_OCULTAS.contains(item.categoria()) && item.repetidoDe() == null
					&& !Boolean.TRUE.equals(item.oculto()));
			exercicio.setTier(item.tier());
			atualizarSecundarios(exercicio, item.secundarios() == null ? List.of() : item.secundarios());
		}
		repository.saveAll(novos);
		return itens.size();
	}

	/** Troca a lista só quando mudou: trocar sempre apagaria e regravaria todas as linhas a cada subida. */
	private static void atualizarSecundarios(Exercicio exercicio, List<Secundario> novos) {
		List<GrupoSecundario> atuais = exercicio.getSecundarios();
		boolean iguais = atuais.size() == novos.size() && IntStream.range(0, novos.size())
				.allMatch(i -> atuais.get(i).getGrupo() == novos.get(i).grupo() && atuais.get(i).getFator().compareTo(novos.get(i).peso()) == 0);
		if (!iguais) {
			atuais.clear();
			novos.forEach(s -> atuais.add(new GrupoSecundario(s.grupo(), s.peso().setScale(2))));
		}
	}

	private List<ItemCatalogo> ler() {
		try (InputStream in = new ClassPathResource(ARQUIVO).getInputStream()) {
			return jsonMapper.readValue(in, new TypeReference<List<ItemCatalogo>>() {
			});
		}
		catch (IOException e) {
			throw new UncheckedIOException("Falha ao ler " + ARQUIVO, e);
		}
	}
}
