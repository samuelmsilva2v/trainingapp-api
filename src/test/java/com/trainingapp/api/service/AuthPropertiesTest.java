package com.trainingapp.api.service;

import com.trainingapp.api.config.AuthProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuthPropertiesTest {

	@Test
	void listaDeEmailsIgnoraCaixaEEspacosEListaVaziaNaoLiberaNinguem() {
		AuthProperties props = new AuthProperties("x", List.of(" Maria@Teste.com ", ""), null, false);

		assertThat(props.permitido("maria@teste.com")).isTrue();
		assertThat(props.permitido("MARIA@TESTE.COM ")).isTrue();
		assertThat(props.permitido("outra@teste.com")).isFalse();
		assertThat(new AuthProperties("x", null, null, false).permitido("maria@teste.com")).isFalse();
	}

	@Test
	void cadastroAbertoLiberaQualquerEmailMesmoSemLista() {
		assertThat(new AuthProperties("x", null, null, true).permitido("qualquer@teste.com")).isTrue();
		assertThat(new AuthProperties("x", List.of("maria@teste.com"), null, true).permitido("outra@teste.com")).isTrue();
	}

	@Test
	void loginComGoogleLigaSoComOClientId() {
		assertThat(new AuthProperties("x", null, "id", false).googleConfigurado()).isTrue();
		assertThat(new AuthProperties("x", null, "", false).googleConfigurado()).isFalse();
		assertThat(new AuthProperties("x", null, null, false).googleConfigurado()).isFalse();
	}
}
