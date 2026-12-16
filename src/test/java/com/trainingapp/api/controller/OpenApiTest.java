package com.trainingapp.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiTest {

	@Autowired
	MockMvc mvc;

	@Test
	void documentacaoAbertaComBearerSoNasRotasProtegidas() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"))
				.andExpect(jsonPath("$.tags[*].name", hasItem("Planos")))
				.andExpect(jsonPath("$.paths['/api/planos'].get.security[0].bearer").exists())
				.andExpect(jsonPath("$.paths['/api/auth/trocar-senha'].post.security[0].bearer").exists())
				.andExpect(jsonPath("$.paths['/api/auth/login'].post.security").doesNotExist())
				.andExpect(jsonPath("$.paths['/api/planos/{id}'].get.responses['200'].content['application/json'].schema['$ref']")
						.value("#/components/schemas/PlanoResponse"))
				.andExpect(jsonPath("$.paths['/api/planos/{id}'].get.responses['404'].content['application/problem+json']").exists())
				.andExpect(jsonPath("$.paths['/api/sessoes/{id}'].put.responses['409'].content['application/json'].schema['$ref']")
						.value("#/components/schemas/SessaoResponse"))
				// Records aninhados de mesmo nome simples se sobrescreveriam num schema só.
				.andExpect(jsonPath("$.components.schemas.SessaoExercicioResponse.properties.metaSeries").exists())
				.andExpect(jsonPath("$.components.schemas.ExercicioResponse.properties.personalizado").exists())
				.andExpect(jsonPath("$.components.schemas.PlanoCompartilhadoItemResponse.properties.exercicioNome").exists())
				.andExpect(jsonPath("$.components.schemas.ItemResponse.properties.cargaAlvo").exists());
	}
}
