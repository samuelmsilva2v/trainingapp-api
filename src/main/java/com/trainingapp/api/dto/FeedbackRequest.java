package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.CategoriaFeedback;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Relato de bug ou sugestão, enviado por e-mail ao desenvolvedor; os campos opcionais ajudam a reproduzir")
public record FeedbackRequest(
		@NotNull CategoriaFeedback categoria,
		@NotBlank @Size(min = 10, max = 2000) String mensagem,
		@Schema(description = "Onde o app roda", allowableValues = {"web", "android"})
		@Pattern(regexp = "web|android") String plataforma,
		@Schema(description = "Versão do app instalada", example = "0.20.0")
		@Size(max = 50) String versaoApp,
		@Schema(description = "Rota da tela em que o usuário estava", example = "/treino")
		@Size(max = 200) String tela,
		@Size(max = 500) String userAgent,
		@Schema(description = "Até 2 imagens em base64 (JPEG, PNG ou WebP), de até 360 KB cada")
		@Size(max = 2) List<byte @NotNull []> imagens) {
}
