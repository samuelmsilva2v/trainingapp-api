package com.trainingapp.api.controller;

import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.dto.PlanoCompartilhadoResponse;
import com.trainingapp.api.dto.PlanoResponse;
import com.trainingapp.api.service.CompartilhamentoDePlano;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Tag(name = "Compartilhamento", description = "Links que entregam uma cópia de um plano a outro usuário")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class CompartilhamentoController {

	private final CompartilhamentoDePlano service;

	public CompartilhamentoController(CompartilhamentoDePlano service) {
		this.service = service;
	}

	@PostMapping("/api/planos/{id}/compartilhar")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Gera um link de compartilhamento", description = "Cada chamada grava uma cópia nova do plano, "
			+ "sem a carga alvo. O link não vence.")
	@ApiResponse(responseCode = "404", description = "Plano não encontrado")
	public PlanoCompartilhadoResponse.LinkResponse compartilhar(@PathVariable UUID id) {
		return service.compartilhar(id);
	}

	@GetMapping("/api/compartilhados/{token}")
	@Operation(summary = "Mostra a prévia de um plano compartilhado")
	@ApiResponse(responseCode = "404", description = "Link inválido ou removido")
	public PlanoCompartilhadoResponse previa(@PathVariable String token) {
		return service.previa(token);
	}

	@PostMapping("/api/compartilhados/{token}/salvar")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Salva o plano compartilhado como um plano novo do usuário")
	@ApiResponse(responseCode = "404", description = "Link inválido ou removido")
	public PlanoResponse salvar(@PathVariable String token,
			@Parameter(description = "Também torna o plano salvo o ativo") @RequestParam(defaultValue = "false") boolean ativar) {
		return service.salvar(token, ativar);
	}
}
