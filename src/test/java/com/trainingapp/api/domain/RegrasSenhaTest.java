package com.trainingapp.api.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegrasSenhaTest {

	@Test
	void aceitaSenhaComTodosOsCriterios() {
		assertThat(RegrasSenha.problema("Senha-Forte-123!")).isNull();
		assertThat(RegrasSenha.problema("Aa1!aaaa")).isNull();
		assertThat(RegrasSenha.problema("Çedilha Ñ 7 ç")).isNull();
	}

	@Test
	void recusaCadaCriterioQueFalta() {
		assertThat(RegrasSenha.problema("Aa1!aaa")).isEqualTo(RegrasSenha.MENSAGEM);
		assertThat(RegrasSenha.problema("sem-maiuscula-1!")).isEqualTo(RegrasSenha.MENSAGEM);
		assertThat(RegrasSenha.problema("SEM-MINUSCULA-1!")).isEqualTo(RegrasSenha.MENSAGEM);
		assertThat(RegrasSenha.problema("Sem-Numero-Aqui!")).isEqualTo(RegrasSenha.MENSAGEM);
		assertThat(RegrasSenha.problema("SemSimbolo123")).isEqualTo(RegrasSenha.MENSAGEM);
		assertThat(RegrasSenha.problema("")).isEqualTo(RegrasSenha.MENSAGEM);
	}

	@Test
	void recusaSenhaMaiorQueOBcryptLe() {
		assertThat(RegrasSenha.problema("Aa1!" + "a".repeat(68))).isNull();
		assertThat(RegrasSenha.problema("Aa1!" + "a".repeat(69))).contains("72 bytes");
		assertThat(RegrasSenha.problema("Aa1!" + "é".repeat(35))).contains("72 bytes");
	}
}
