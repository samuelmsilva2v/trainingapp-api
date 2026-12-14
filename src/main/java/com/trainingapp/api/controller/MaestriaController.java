package com.trainingapp.api.controller;

import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.dto.MaestriaResponse;
import com.trainingapp.api.service.GamificacaoService;

import java.time.LocalDate;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/maestria")
@Tag(name = "Gamificação", description = "XP, nível, streak, recordes, conquistas e desafios")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class MaestriaController {

	private final GamificacaoService service;

	public MaestriaController(GamificacaoService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Maestria por grupo muscular e por exercício",
			description = "Séries concluídas em treinos concluídos (drop-set conta uma), só o grupo principal do exercício. "
					+ "Nível do grupo em 10 × n^1,5 séries; selo do exercício em 10, 50, 150 e 400 (sempre do histórico todo). "
					+ "`de` e `ate` (dias inclusivos, fuso da API) limitam só o `periodo` de cada exercício; 422 se `de` > `ate`.")
	public MaestriaResponse maestria(
			@Parameter(description = "Primeiro dia do período") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
			@Parameter(description = "Último dia do período") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
		return service.maestria(de, ate);
	}
}
