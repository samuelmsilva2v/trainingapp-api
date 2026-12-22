package com.trainingapp.api.controller;

import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.dto.ExercicioRequest;
import com.trainingapp.api.dto.ExercicioResponse;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.service.ExercicioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exercicios")
@Tag(name = "Exercícios", description = "Catálogo de exercícios e exercícios próprios do usuário")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class ExercicioController {

	private final ExercicioService service;

	public ExercicioController(ExercicioService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Busca no catálogo", description = "Devolve os exercícios disponíveis do catálogo e os próprios do usuário.")
	public List<ExercicioResponse> listar(@Parameter(description = "Filtra por grupo muscular") @RequestParam(required = false) GrupoMuscular grupo,
			@Parameter(description = "Palavras do nome ou do grupo, em qualquer ordem; entende apelidos e ignora acento e caixa") @RequestParam(required = false) String busca) {
		return service.listar(grupo, busca);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria um exercício próprio")
	@ApiResponse(responseCode = "422", description = "Limite de exercícios próprios atingido")
	public ExercicioResponse criar(@Valid @RequestBody ExercicioRequest request) {
		return service.criar(request);
	}
}
