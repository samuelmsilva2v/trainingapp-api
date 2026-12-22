package com.trainingapp.api.model.enums;

/** Como a pessoa se identifica: muda a saudação e o desenho do corpo. */
public enum Genero {
	MASCULINO, FEMININO, OUTRO;

	/** Só há dois desenhos; o masculino é o padrão. */
	public ModeloCorpo modeloCorpo() {
		return this == FEMININO ? ModeloCorpo.FEMININO : ModeloCorpo.MASCULINO;
	}
}
