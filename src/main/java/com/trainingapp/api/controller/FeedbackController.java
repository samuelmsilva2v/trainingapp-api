package com.trainingapp.api.controller;

import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.dto.FeedbackRequest;
import com.trainingapp.api.service.FeedbackService;
import com.trainingapp.api.security.UsuarioAtual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
@Tag(name = "Feedback", description = "Mensagens do usuário para o desenvolvedor")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class FeedbackController {

	private final UsuarioAtual usuarioAtual;
	private final FeedbackService service;

	public FeedbackController(UsuarioAtual usuarioAtual, FeedbackService service) {
		this.usuarioAtual = usuarioAtual;
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Envia um feedback")
	@ApiResponse(responseCode = "400", description = "Campo inválido, ou imagem acima de 360 KB ou em formato não aceito")
	@ApiResponse(responseCode = "404", description = "Feedback desligado neste ambiente")
	@ApiResponse(responseCode = "429", description = "Limite de envios do dia atingido")
	public void enviar(@Valid @RequestBody FeedbackRequest request) {
		service.enviar(usuarioAtual.obter(), request);
	}
}
