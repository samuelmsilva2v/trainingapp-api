package com.trainingapp.api.exception;

import com.trainingapp.api.dto.SessaoResponse;

public class SessaoDesatualizadaException extends RuntimeException {

	private final transient SessaoResponse atual;

	public SessaoDesatualizadaException(SessaoResponse atual) {
		super("O treino foi alterado em outro aparelho");
		this.atual = atual;
	}

	public SessaoResponse atual() {
		return atual;
	}
}
