package com.trainingapp.api.controller;

import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.dto.PlanoRequest;
import com.trainingapp.api.dto.PlanoResponse;
import com.trainingapp.api.dto.PlanoResumoResponse;
import com.trainingapp.api.service.PlanoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/planos")
@Tag(name = "Planos", description = "Planos de treino do usuário: dias em rotação e exercícios com metas")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class PlanoController {

	private final PlanoService service;

	public PlanoController(PlanoService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Lista os planos do usuário")
	public List<PlanoResumoResponse> listar() {
		return service.listar();
	}

	@GetMapping("/{id}")
	@Operation(summary = "Obtém um plano completo")
	@ApiResponse(responseCode = "404", description = "Plano não encontrado")
	public PlanoResponse obter(@PathVariable UUID id) {
		return service.obter(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria um plano", description = "Recebe o plano inteiro; a ordem das listas é a ordem de execução. "
			+ "O primeiro plano do usuário já nasce ativo.")
	@ApiResponse(responseCode = "422", description = "Limite de planos atingido, exercício indisponível ou repsMin maior que repsMax")
	public PlanoResponse criar(@Valid @RequestBody PlanoRequest request) {
		return service.criar(request);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Substitui um plano", description = "Recebe o plano inteiro, que troca dias e exercícios. "
			+ "O histórico de treinos não muda.")
	@ApiResponse(responseCode = "404", description = "Plano não encontrado")
	@ApiResponse(responseCode = "422", description = "Exercício indisponível ou repsMin maior que repsMax")
	public PlanoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody PlanoRequest request) {
		return service.atualizar(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui um plano", description = "Se era o ativo, o plano mais recente passa a ser o ativo.")
	@ApiResponse(responseCode = "404", description = "Plano não encontrado")
	public void excluir(@PathVariable UUID id) {
		service.excluir(id);
	}

	@PostMapping("/{id}/ativar")
	@Operation(summary = "Torna o plano ativo", description = "Só um plano fica ativo por vez.")
	@ApiResponse(responseCode = "404", description = "Plano não encontrado")
	public PlanoResponse ativar(@PathVariable UUID id) {
		return service.ativar(id);
	}
}
