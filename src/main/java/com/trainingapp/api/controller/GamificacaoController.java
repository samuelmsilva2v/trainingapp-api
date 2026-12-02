package com.trainingapp.api.controller;

import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.dto.GamificacaoResponse;
import com.trainingapp.api.service.GamificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gamificacao")
@Tag(name = "Gamificação", description = "XP, nível, streak, recordes, conquistas e desafios")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class GamificacaoController {

	private final GamificacaoService service;

	public GamificacaoController(GamificacaoService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Resumo da gamificação do usuário", description = "Calculado no servidor a partir dos eventos de XP.")
	public GamificacaoResponse resumo() {
		return service.resumo();
	}
}
