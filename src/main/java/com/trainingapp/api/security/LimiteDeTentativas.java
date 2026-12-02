package com.trainingapp.api.security;

import com.trainingapp.api.exception.ErroDeAutenticacaoException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

// shortcut: contador em memoria, vale para uma instancia so e zera ao reiniciar; com mais de uma, mover para o banco ou Redis.
@Component
public class LimiteDeTentativas {

	static final int MAXIMO = 5;
	static final Duration JANELA = Duration.ofMinutes(15);

	private record Contagem(int tentativas, Instant desde, Instant bloqueadoAte) {
	}

	private final ConcurrentHashMap<String, Contagem> contagens = new ConcurrentHashMap<>();
	private final Clock relogio;

	public LimiteDeTentativas(Clock relogio) {
		this.relogio = relogio;
	}

	public void tentar(String chave) {
		tentar(chave, MAXIMO);
	}

	// Conta antes de conferir a senha: checar e contar depois deixaria uma rajada paralela passar.
	public void tentar(String chave, int maximo) {
		Instant agora = Instant.now(relogio);
		if (contagens.size() > 10_000) {
			contagens.values().removeIf(c -> c.desde().plus(JANELA).isBefore(agora));
		}
		contagens.compute(chave, (k, atual) -> {
			if (atual != null && atual.bloqueadoAte() != null && atual.bloqueadoAte().isAfter(agora)) {
				throw new ErroDeAutenticacaoException(HttpStatus.TOO_MANY_REQUESTS,
						"Muitas tentativas. Aguarde alguns minutos e tente de novo.");
			}
			if (atual == null || atual.desde().plus(JANELA).isBefore(agora)) {
				atual = new Contagem(0, agora, null);
			}
			int n = atual.tentativas() + 1;
			return new Contagem(n, atual.desde(), n >= maximo ? agora.plus(JANELA) : atual.bloqueadoAte());
		});
	}

	public void limpar(String chave) {
		contagens.remove(chave);
	}
}
