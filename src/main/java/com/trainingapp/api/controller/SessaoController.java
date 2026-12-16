package com.trainingapp.api.controller;

import com.trainingapp.api.dto.AnteriorResponse;
import com.trainingapp.api.dto.HojeResponse;
import com.trainingapp.api.dto.ProximoDiaRequest;
import com.trainingapp.api.dto.SessaoRequest;
import com.trainingapp.api.dto.SessaoResponse;
import com.trainingapp.api.dto.SessaoResumoResponse;
import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.service.SessaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Validated
@Tag(name = "Sessões", description = "Treino do dia, execução das sessões e histórico")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class SessaoController {

	private final SessaoService service;

	public SessaoController(SessaoService service) {
		this.service = service;
	}

	@GetMapping("/hoje")
	@Operation(summary = "Treino de hoje", description = "Plano ativo, próximo dia da rotação e a sessão em andamento, se houver.")
	public HojeResponse hoje() {
		return service.hoje();
	}

	@PostMapping("/hoje/pular")
	@Operation(summary = "Pula o dia de treino", description = "Avança a rotação do plano ativo sem registrar sessão.")
	@ApiResponse(responseCode = "422", description = "Há treino em andamento, não há plano ativo ou o plano não tem dias")
	public HojeResponse pular() {
		return service.pular();
	}

	@PutMapping("/hoje/proximo-dia")
	@Operation(summary = "Escolhe o próximo dia", description = "Grava o dia informado como o próximo da rotação do plano ativo, sem registrar sessão.")
	@ApiResponse(responseCode = "400", description = "Sem diaOrdem")
	@ApiResponse(responseCode = "422", description = "Há treino em andamento, não há plano ativo ou o dia não existe no plano")
	public HojeResponse escolherProximoDia(@Valid @RequestBody ProximoDiaRequest request) {
		return service.escolherProximoDia(request.diaOrdem());
	}

	@GetMapping("/sessoes")
	@Operation(summary = "Histórico de treinos", description = "Sessões concluídas e abandonadas, da mais recente para a mais antiga.")
	public List<SessaoResumoResponse> historico(
			@Parameter(description = "Página, a partir de 0") @RequestParam(defaultValue = "0") @Min(0) int pagina,
			@Parameter(description = "Sessões por página, de 1 a 100") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
		return service.historico(pagina, tamanho);
	}

	@GetMapping("/sessoes/anteriores")
	@Operation(summary = "Último treino de cada exercício", description = "Séries concluídas da última vez em que cada exercício "
			+ "foi feito (de preferência no plano informado); servem de valores iniciais da sessão.")
	public List<AnteriorResponse> anteriores(
			@Parameter(description = "Ids dos exercícios, até 30") @RequestParam @Size(max = 30) List<UUID> exercicioIds,
			@Parameter(description = "Plano do treino; sem treino do exercício nele, vale o último de qualquer plano")
			@RequestParam(required = false) UUID planoId) {
		return service.anteriores(exercicioIds, planoId);
	}

	@GetMapping("/sessoes/{id}")
	@Operation(summary = "Obtém uma sessão com as séries")
	@ApiResponse(responseCode = "404", description = "Sessão não encontrada")
	public SessaoResponse obter(@PathVariable UUID id) {
		return service.obter(id);
	}

	@DeleteMapping("/sessoes/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Apaga uma sessão do histórico", description = "Estorna o XP do treino; o de conquistas e desafios fica.")
	@ApiResponse(responseCode = "404", description = "Sessão não encontrada")
	@ApiResponse(responseCode = "422", description = "A sessão ainda está em andamento")
	public void excluir(@PathVariable UUID id) {
		service.excluir(id);
	}

	@PutMapping("/sessoes/{id}")
	@Operation(summary = "Grava a sessão inteira (upsert idempotente)", description = "Ids de sessão e séries são gerados no cliente; "
			+ "o último a escrever vence pelo atualizadoEm. Sessão encerrada não muda mais e concluir avança a rotação.")
	@ApiResponse(responseCode = "409", description = "Escrita mais antiga que a salva; o corpo traz a sessão atual",
			content = @Content(schema = @Schema(implementation = SessaoResponse.class)))
	@ApiResponse(responseCode = "422", description = "Regra violada: outro treino em andamento, registro retroativo, datas ou séries inválidas")
	public SessaoResponse salvar(@PathVariable UUID id, @Valid @RequestBody SessaoRequest request) {
		return service.salvar(id, request);
	}
}
