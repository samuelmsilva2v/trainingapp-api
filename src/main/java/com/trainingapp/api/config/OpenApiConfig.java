package com.trainingapp.api.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@OpenAPIDefinition(info = @Info(title = "TrainingApp API", version = "v1",
		description = "Planos de treino, execução das sessões, histórico e gamificação."))
@SecurityScheme(name = OpenApiConfig.BEARER, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
		description = "Access token de 15 min devolvido por /api/auth/login, /google ou /refresh.")
public class OpenApiConfig {

	public static final String BEARER = "bearer";

	/**
	 * Um @ApiResponse de erro sem content herda o schema do retorno do método, e o springdoc deixa de gerar o 200.
	 * Aqui os 4xx passam a mostrar o ProblemDetail do ApiExceptionHandler e o 200 volta com o schema que foi parar neles.
	 */
	@Bean
	OperationCustomizer respostasDeErro() {
		return (operation, handlerMethod) -> {
			ApiResponses respostas = operation.getResponses();
			Set<String> comContent = Arrays.stream(handlerMethod.getMethod().getAnnotationsByType(ApiResponse.class))
					.filter(a -> a.content().length > 0).map(ApiResponse::responseCode).collect(Collectors.toSet());
			Content sucesso = null;
			for (var resposta : respostas.entrySet()) {
				if (resposta.getKey().startsWith("4") && !comContent.contains(resposta.getKey())) {
					if (sucesso == null) {
						sucesso = resposta.getValue().getContent();
					}
					resposta.getValue().setContent(problema());
				}
			}
			if (sucesso != null && respostas.keySet().stream().noneMatch(c -> c.startsWith("2"))) {
				respostas.addApiResponse("200", new io.swagger.v3.oas.models.responses.ApiResponse().description("OK").content(sucesso));
			}
			return operation;
		};
	}

	private static Content problema() {
		return new Content().addMediaType("application/problem+json", new MediaType().schema(new ObjectSchema()
				.addProperty("type", new StringSchema())
				.addProperty("title", new StringSchema())
				.addProperty("status", new IntegerSchema())
				.addProperty("detail", new StringSchema().description("Mensagem para mostrar ao usuário"))
				.addProperty("instance", new StringSchema())));
	}
}
