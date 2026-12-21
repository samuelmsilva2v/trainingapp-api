package com.trainingapp.api.controller;

import com.trainingapp.api.exception.RegraNegocioException;
import com.trainingapp.api.dto.PerfilRequest;
import com.trainingapp.api.dto.PerfilResponse;
import com.trainingapp.api.dto.ModeloCorpoRequest;
import com.trainingapp.api.dto.TemaRequest;
import com.trainingapp.api.model.FotoPerfil;
import com.trainingapp.api.model.Usuario;
import com.trainingapp.api.repository.UsuarioRepository;
import com.trainingapp.api.service.FeedbackService;
import com.trainingapp.api.service.FotoPerfilService;
import com.trainingapp.api.service.GamificacaoService;
import com.trainingapp.api.domain.Temas;
import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.security.UsuarioAtual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/perfil")
@Tag(name = "Perfil", description = "Dados da conta, tema e foto de perfil")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class PerfilController {

	private final UsuarioAtual usuarioAtual;
	private final UsuarioRepository repository;
	private final FeedbackService feedback;
	private final FotoPerfilService fotos;
	private final GamificacaoService gamificacao;

	public PerfilController(UsuarioAtual usuarioAtual, UsuarioRepository repository, FeedbackService feedback, FotoPerfilService fotos,
			GamificacaoService gamificacao) {
		this.usuarioAtual = usuarioAtual;
		this.repository = repository;
		this.feedback = feedback;
		this.fotos = fotos;
		this.gamificacao = gamificacao;
	}

	@GetMapping
	@Operation(summary = "Obtém o perfil do usuário")
	public PerfilResponse obter() {
		return PerfilResponse.de(usuarioAtual.obter(), feedback.ativo());
	}

	@PutMapping
	@Transactional
	@Operation(summary = "Atualiza nome e lembrete de pesagem")
	public PerfilResponse atualizar(@Valid @RequestBody PerfilRequest request) {
		Usuario usuario = usuarioAtual.obter();
		usuario.setNome(request.nome());
		usuario.setLembretePesoDias(request.lembretePesoDias());
		return PerfilResponse.de(repository.save(usuario), feedback.ativo());
	}

	/** O tema acompanha a conta em qualquer aparelho; só aceita tema já liberado pelo nível. */
	@PutMapping("/tema")
	@Transactional
	@Operation(summary = "Escolhe o tema do app", description = "O tema acompanha a conta em qualquer aparelho.")
	@ApiResponse(responseCode = "400", description = "Tema desconhecido")
	@ApiResponse(responseCode = "422", description = "Tema ainda não liberado para o nível do usuário")
	public PerfilResponse escolherTema(@Valid @RequestBody TemaRequest request) {
		if (!Temas.existe(request.tema())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tema desconhecido");
		}
		Usuario usuario = usuarioAtual.obter();
		if (!Temas.liberado(request.tema(), gamificacao.nivel(usuario))) {
			throw new RegraNegocioException("Tema ainda não liberado para o seu nível");
		}
		usuario.setTema(request.tema());
		return PerfilResponse.de(repository.save(usuario), feedback.ativo());
	}

	@PutMapping("/modelo-corpo")
	@Transactional
	@Operation(summary = "Escolhe o desenho do mapa do corpo", description = "Masculino ou feminino; acompanha a conta em qualquer aparelho.")
	public PerfilResponse escolherModeloCorpo(@Valid @RequestBody ModeloCorpoRequest request) {
		Usuario usuario = usuarioAtual.obter();
		usuario.setModeloCorpo(request.modeloCorpo());
		return PerfilResponse.de(repository.save(usuario), feedback.ativo());
	}

	@GetMapping("/foto")
	@Operation(summary = "Baixa a foto de perfil enviada pelo usuário")
	@ApiResponse(responseCode = "200", description = "Imagem JPEG, PNG ou WebP", content = {
			@Content(mediaType = "image/jpeg"), @Content(mediaType = "image/png"), @Content(mediaType = "image/webp")})
	@ApiResponse(responseCode = "404", description = "O usuário não enviou foto")
	public ResponseEntity<byte[]> foto() {
		FotoPerfil foto = fotos.obter(usuarioAtual.obter());
		return ResponseEntity.ok().contentType(MediaType.parseMediaType(foto.getContentType()))
				.cacheControl(CacheControl.noStore()).body(foto.getBytes());
	}

	@PutMapping("/foto")
	@Transactional
	@Operation(summary = "Envia a foto de perfil", description = "Corpo com os bytes da imagem (JPEG, PNG ou WebP), até 1 MB.")
	@ApiResponse(responseCode = "400", description = "Imagem vazia, acima de 1 MB ou em formato não aceito")
	public PerfilResponse enviarFoto(@RequestBody byte[] imagem) {
		Usuario usuario = usuarioAtual.obter();
		fotos.salvar(usuario, imagem);
		return PerfilResponse.de(repository.save(usuario), feedback.ativo());
	}

	@DeleteMapping("/foto")
	@Transactional
	@Operation(summary = "Remove a foto de perfil", description = "Volta para a foto padrão.")
	public PerfilResponse removerFoto() {
		Usuario usuario = usuarioAtual.obter();
		fotos.remover(usuario);
		return PerfilResponse.de(repository.save(usuario), feedback.ativo());
	}
}
