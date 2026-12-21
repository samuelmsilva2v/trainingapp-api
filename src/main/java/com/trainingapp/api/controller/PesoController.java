package com.trainingapp.api.controller;

import com.trainingapp.api.exception.RegraNegocioException;
import com.trainingapp.api.dto.PesoRequest;
import com.trainingapp.api.dto.PesoResponse;
import com.trainingapp.api.model.RegistroPeso;
import com.trainingapp.api.model.Usuario;
import com.trainingapp.api.repository.RegistroPesoRepository;
import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.security.UsuarioAtual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/peso")
@Tag(name = "Peso corporal", description = "Pesagens do usuário, uma por dia")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class PesoController {

	private final UsuarioAtual usuarioAtual;
	private final RegistroPesoRepository repository;
	private final Clock relogio;

	public PesoController(UsuarioAtual usuarioAtual, RegistroPesoRepository repository, Clock relogio) {
		this.usuarioAtual = usuarioAtual;
		this.repository = repository;
		this.relogio = relogio;
	}

	@GetMapping
	@Operation(summary = "Lista as pesagens", description = "Da mais antiga para a mais recente.")
	public List<PesoResponse> listar() {
		return repository.findByUsuarioIdOrderByDataAsc(usuarioAtual.obter().getId()).stream().map(PesoResponse::de).toList();
	}

	@PutMapping("/{data}")
	@Transactional
	@Operation(summary = "Registra a pesagem do dia", description = "Substitui a pesagem que já houver na data.")
	@ApiResponse(responseCode = "422", description = "Data no futuro")
	public PesoResponse registrar(
			@Parameter(description = "Data da pesagem (AAAA-MM-DD)") @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
			@Valid @RequestBody PesoRequest request) {
		// O "hoje" vem do aparelho, que pode estar num fuso adiantado (até UTC+14) em relação ao da API.
		if (data.isAfter(LocalDate.now(relogio.withZone(java.time.ZoneOffset.ofHours(14))))) {
			throw new RegraNegocioException("A data da pesagem não pode ser futura");
		}
		Usuario usuario = usuarioAtual.obter();
		RegistroPeso registro = repository.findByUsuarioIdAndData(usuario.getId(), data).orElseGet(() -> {
			RegistroPeso novo = new RegistroPeso();
			novo.setUsuario(usuario);
			novo.setData(data);
			return novo;
		});
		registro.setPesoKg(request.pesoKg());
		return PesoResponse.de(repository.save(registro));
	}

	@DeleteMapping("/{data}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	@Operation(summary = "Apaga a pesagem de uma data", description = "Responde 204 mesmo sem pesagem na data.")
	public void excluir(
			@Parameter(description = "Data da pesagem (AAAA-MM-DD)") @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
		repository.deleteByUsuarioIdAndData(usuarioAtual.obter().getId(), data);
	}
}
