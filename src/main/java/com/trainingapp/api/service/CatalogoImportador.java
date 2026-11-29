package com.trainingapp.api.service;

import com.trainingapp.api.model.Equipamento;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.GrupoMuscular;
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

@Component
public class CatalogoImportador {

	static final String ARQUIVO = "catalogo/exercicios.json";

	static final Set<String> CATEGORIAS_OCULTAS = Set.of("cardio", "stretching", "plyometrics", "strongman");

	record ItemCatalogo(String slug, String nome, GrupoMuscular grupoMuscular, Equipamento equipamento, String categoria,
			BigDecimal fatorXp, String repetidoDe) {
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
			// Categorias fora de series x reps x kg (api#42) e repetidos de outro exercicio (tools/catalogo/repetidos.txt).
			exercicio.setDisponivel(!CATEGORIAS_OCULTAS.contains(item.categoria()) && item.repetidoDe() == null);
			exercicio.setFatorXp(item.fatorXp());
		}
		repository.saveAll(novos);
		return itens.size();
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
