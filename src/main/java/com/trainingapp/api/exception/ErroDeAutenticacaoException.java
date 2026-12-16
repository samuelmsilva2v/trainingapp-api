package com.trainingapp.api.exception;

import org.springframework.http.HttpStatus;

public class ErroDeAutenticacaoException extends RuntimeException {

	/** O app reage a este código no 403 do login com a opção de reenviar o link de confirmação. */
	public static final String EMAIL_NAO_CONFIRMADO = "EMAIL_NAO_CONFIRMADO";

	private final HttpStatus status;
	private final String codigo;

	public ErroDeAutenticacaoException(HttpStatus status, String mensagem) {
		this(status, mensagem, null);
	}

	public ErroDeAutenticacaoException(HttpStatus status, String mensagem, String codigo) {
		super(mensagem);
		this.status = status;
		this.codigo = codigo;
	}

	public HttpStatus status() {
		return status;
	}

	/** Identifica o erro para o cliente sem depender do texto; nulo quando o status basta. */
	public String codigo() {
		return codigo;
	}
}
