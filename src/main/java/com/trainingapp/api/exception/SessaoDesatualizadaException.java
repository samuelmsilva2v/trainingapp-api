package com.trainingapp.api.exception;

import com.trainingapp.api.dto.SessaoResponse;

public class SessaoDesatualizadaException extends RuntimeException {

	private final transient SessaoResponse atual;

	public SessaoDesatualizadaException(SessaoResponse atual) {
		super("A sessao foi alterada depois desta escrita");
		this.atual = atual;
	}

	public SessaoResponse atual() {
		return atual;
	}
}
