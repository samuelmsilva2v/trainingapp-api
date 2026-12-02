package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.CategoriaFeedback;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Relato de bug ou sugestão, enviado por e-mail ao desenvolvedor; os campos opcionais ajudam a reproduzir")
public record FeedbackRequest(
		@Schema(description = "Nome de quem envia")
		@NotBlank @Size(max = 100) String nome,
		@NotNull CategoriaFeedback categoria,
		@NotBlank @Size(min = 10, max = 2000) String mensagem,
		@Schema(description = "Onde o app roda", allowableValues = {"web", "android"})
		@Pattern(regexp = "web|android") String plataforma,
		@Schema(description = "Versão do app instalada", example = "0.20.0")
		@Size(max = 50) String versaoApp,
		@Schema(description = "Rota da tela em que o usuário estava", example = "/treino")
		@Size(max = 200) String tela,
		@Size(max = 500) String userAgent) {
}
