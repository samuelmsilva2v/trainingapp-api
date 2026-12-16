package com.trainingapp.api.security;

public interface VerificadorGoogle {

	record Identidade(String sub, String email, boolean emailVerificado, String nome, String foto) {

		public Identidade(String sub, String email, boolean emailVerificado, String nome) {
			this(sub, email, emailVerificado, nome, null);
		}
	}

	Identidade verificarIdToken(String idToken);
}
