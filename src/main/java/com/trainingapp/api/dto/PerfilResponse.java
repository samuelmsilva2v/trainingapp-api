package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.Genero;
import com.trainingapp.api.model.enums.TipoFoto;
import com.trainingapp.api.model.enums.ModeloCorpo;
import com.trainingapp.api.model.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Perfil do usuário logado")
public record PerfilResponse(String nome, String email,
		@Schema(description = "A conta tem senha; conta só do Google não tem")
		boolean temSenha,
		@Schema(description = "A cada quantos dias lembrar de registrar o peso; nulo = sem lembrete")
		Integer lembretePesoDias,
		@Schema(description = "O envio de feedback está ligado neste ambiente")
		boolean feedbackAtivo,
		TipoFoto tipoFoto,
		@Schema(description = "Foto da conta Google; nula se a conta nunca entrou pelo Google")
		String fotoGoogleUrl,
		@Schema(description = "Tema escolhido: escuro ou claro; nulo se a conta nunca escolheu", example = "escuro")
		String tema,
		@Schema(description = "Desenho do mapa do corpo")
		ModeloCorpo modeloCorpo,
		@Schema(description = "Gênero informado; nulo se a pessoa ainda não respondeu")
		Genero genero) {

	public static PerfilResponse de(Usuario usuario, boolean feedbackAtivo) {
		return new PerfilResponse(usuario.getNome(), usuario.getEmail(), usuario.getSenhaHash() != null, usuario.getLembretePesoDias(),
				feedbackAtivo, usuario.getTipoFoto(), usuario.getFotoGoogleUrl(), usuario.getTema(),
				usuario.getModeloCorpo(), usuario.getGenero());
	}
}
