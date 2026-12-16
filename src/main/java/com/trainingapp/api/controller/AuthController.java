package com.trainingapp.api.controller;

import com.trainingapp.api.config.AuthProperties;
import com.trainingapp.api.dto.AcessoResponse;
import com.trainingapp.api.dto.AuthConfigResponse;
import com.trainingapp.api.dto.CadastroRequest;
import com.trainingapp.api.dto.EmailRequest;
import com.trainingapp.api.dto.ExcluirContaRequest;
import com.trainingapp.api.dto.GoogleTokenRequest;
import com.trainingapp.api.dto.LoginRequest;
import com.trainingapp.api.dto.RedefinirSenhaRequest;
import com.trainingapp.api.dto.RefreshRequest;
import com.trainingapp.api.dto.TokenRequest;
import com.trainingapp.api.dto.TrocarSenhaRequest;
import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Cadastro, login com senha ou Google, refresh token e conta. "
		+ "O refresh token vai sempre no corpo (o app o guarda no Keystore do Android).")
public class AuthController {

	private final AuthService auth;
	private final AuthProperties props;
	private final String versao;

	public AuthController(AuthService auth, AuthProperties props, @Value("${trainingapp.versao:dev}") String versao) {
		this.auth = auth;
		this.props = props;
		this.versao = versao;
	}

	@GetMapping("/config")
	@Operation(summary = "Configuração pública do login", description = "Client id do Google, vazio quando o login Google está "
			+ "desligado, e a versão do build; a esteira usa a versão para confirmar que o deploy subiu.")
	public AuthConfigResponse config() {
		return new AuthConfigResponse(props.googleConfigurado() ? props.googleClientId() : "", versao);
	}

	@PostMapping("/cadastro")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cadastra com e-mail e senha", description = "Envia o e-mail de confirmação. Responde igual se o e-mail "
			+ "já tiver conta, para não revelar quem é cadastrado.")
	@ApiResponse(responseCode = "403", description = "E-mail fora da lista de permitidos")
	@ApiResponse(responseCode = "422", description = "Senha fraca")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public void cadastrar(@Valid @RequestBody CadastroRequest request, HttpServletRequest http) {
		auth.cadastrar(request, http.getRemoteAddr());
	}

	@PostMapping("/confirmar-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Confirma o e-mail pelo token do link enviado")
	@ApiResponse(responseCode = "400", description = "Link inválido ou expirado")
	public void confirmarEmail(@Valid @RequestBody TokenRequest request) {
		auth.confirmarEmail(request.token());
	}

	@PostMapping("/login")
	@Operation(summary = "Entra com e-mail e senha", description = "Devolve o access token e o refresh token no corpo.")
	@ApiResponse(responseCode = "401", description = "E-mail ou senha incorretos")
	@ApiResponse(responseCode = "403", description = "E-mail não confirmado ou fora da lista de permitidos")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas")
	public AcessoResponse entrar(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
		return entregar(auth.entrar(request, http.getRemoteAddr()));
	}

	@PostMapping("/google/token")
	@Operation(summary = "Entra com o Google (ID token)", description = "O app obtém o ID token pelo Credential Manager do Android.")
	@ApiResponse(responseCode = "403", description = "Conta Google sem e-mail verificado, ligada a outra conta ou fora da lista")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public AcessoResponse entrarComGoogleIdToken(@Valid @RequestBody GoogleTokenRequest request, HttpServletRequest http) {
		return entregar(auth.entrarComGoogleIdToken(request.idToken(), http.getRemoteAddr()));
	}

	@PostMapping("/refresh")
	@Operation(summary = "Renova o access token", description = "O refresh não rotaciona; cada uso estende o prazo de 1 ano.")
	@ApiResponse(responseCode = "401", description = "Sessão expirada ou revogada")
	public AcessoResponse renovar(@Valid @RequestBody(required = false) RefreshRequest corpo) {
		return auth.renovar(corpo == null ? null : corpo.refresh());
	}

	@PostMapping("/sair")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Sai deste aparelho", description = "Revoga o refresh token.")
	@ApiResponse(responseCode = "204", description = "Saiu")
	public void sair(@Valid @RequestBody(required = false) RefreshRequest corpo) {
		auth.sair(corpo == null ? null : corpo.refresh());
	}

	@PostMapping("/sair-todos")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Sai de todos os aparelhos", description = "Revoga todos os refresh tokens do usuário.")
	@ApiResponse(responseCode = "204", description = "Saiu de todos")
	@SecurityRequirement(name = OpenApiConfig.BEARER)
	public void sairDeTodos() {
		auth.sairDeTodosOsAparelhos();
	}

	@PostMapping("/esqueci-senha")
	@ResponseStatus(HttpStatus.ACCEPTED)
	@Operation(summary = "Pede o link para redefinir a senha", description = "Responde 202 exista ou não a conta.")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public void esqueciSenha(@Valid @RequestBody EmailRequest request, HttpServletRequest http) {
		auth.esqueciSenha(request.email(), http.getRemoteAddr());
	}

	@PostMapping("/reenviar-confirmacao")
	@ResponseStatus(HttpStatus.ACCEPTED)
	@Operation(summary = "Reenvia o link de confirmação do e-mail", description = "Só para conta de senha ainda não "
			+ "confirmada; o link anterior deixa de valer. Responde 202 exista ou não a conta.")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public void reenviarConfirmacao(@Valid @RequestBody EmailRequest request, HttpServletRequest http) {
		auth.reenviarConfirmacao(request.email(), http.getRemoteAddr());
	}

	@PostMapping("/redefinir-senha")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Redefine a senha pelo token do link", description = "Também confirma o e-mail e derruba todos os aparelhos.")
	@ApiResponse(responseCode = "400", description = "Link inválido ou expirado")
	@ApiResponse(responseCode = "422", description = "Senha fraca")
	public void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest request) {
		auth.redefinirSenha(request.token(), request.senha());
	}

	@PostMapping("/trocar-senha")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Troca a senha", description = "Mantém este aparelho conectado e derruba os outros.")
	@ApiResponse(responseCode = "422", description = "Senha atual incorreta, conta sem senha ou senha nova fraca")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas")
	@SecurityRequirement(name = OpenApiConfig.BEARER)
	public void trocarSenha(@Valid @RequestBody TrocarSenhaRequest request) {
		auth.trocarSenha(request.senhaAtual(), request.novaSenha(), request.refresh());
	}

	@PostMapping("/excluir-conta")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a conta e todos os dados", description = "Exige a senha ou um novo login Google da mesma conta. "
			+ "Não tem volta.")
	@ApiResponse(responseCode = "204", description = "Conta excluída")
	@ApiResponse(responseCode = "403", description = "Conta Google diferente da ligada à conta")
	@ApiResponse(responseCode = "422", description = "Senha incorreta ou nenhuma confirmação enviada")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas")
	@SecurityRequirement(name = OpenApiConfig.BEARER)
	public void excluirConta(@Valid @RequestBody ExcluirContaRequest request) {
		auth.excluirConta(request.senha(), request.idToken());
	}

	private AcessoResponse entregar(AuthService.Login login) {
		return login.acesso().comRefresh(login.refresh());
	}
}
