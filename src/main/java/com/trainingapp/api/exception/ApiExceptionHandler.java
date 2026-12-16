package com.trainingapp.api.exception;

import com.trainingapp.api.dto.SessaoResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(RecursoNaoEncontradoException.class)
	ProblemDetail recursoNaoEncontrado(RecursoNaoEncontradoException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	// Corrida entre dois envios: a chave única barrou um; reenviar resolve (PUT idempotente).
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail conflitoConcorrente(DataIntegrityViolationException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
				"Conflito com outra requisição simultânea; tente de novo");
	}

	@ExceptionHandler(ErroDeAutenticacaoException.class)
	ProblemDetail autenticacao(ErroDeAutenticacaoException e) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(e.status(), e.getMessage());
		if (e.codigo() != null) {
			problema.setProperty("codigo", e.codigo());
		}
		return problema;
	}

	@ExceptionHandler(SessaoDesatualizadaException.class)
	ResponseEntity<SessaoResponse> sessaoDesatualizada(SessaoDesatualizadaException e) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(e.atual());
	}

	@ExceptionHandler(RegraDeNegocioException.class)
	ProblemDetail regraDeNegocio(RegraDeNegocioException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
	}
}
