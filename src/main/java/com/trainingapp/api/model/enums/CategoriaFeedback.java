package com.trainingapp.api.model.enums;

public enum CategoriaFeedback {
	BUG("Bug"), SUGESTAO("Sugestão"), EXERCICIO("Exercício ou catálogo"), OUTRO("Outros"),
	/** Só os APKs até a v0.28.0 enviam estas duas; hoje são SUGESTAO. */
	MELHORIA("Melhoria"), FUNCIONALIDADE("Funcionalidade");

	private final String rotulo;

	CategoriaFeedback(String rotulo) {
		this.rotulo = rotulo;
	}

	public String rotulo() {
		return rotulo;
	}
}
