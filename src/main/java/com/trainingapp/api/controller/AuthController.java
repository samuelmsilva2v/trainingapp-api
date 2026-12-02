package com.trainingapp.api.controller;

import com.trainingapp.api.config.AuthProperties;
import com.trainingapp.api.dto.AcessoResponse;
import com.trainingapp.api.dto.AuthConfigResponse;
import com.trainingapp.api.dto.CadastroRequest;
import com.trainingapp.api.dto.EmailRequest;
import com.trainingapp.api.dto.ExcluirContaRequest;
import com.trainingapp.api.dto.GoogleRequest;
import com.trainingapp.api.dto.GoogleTokenRequest;
import com.trainingapp.api.dto.LoginRequest;
import com.trainingapp.api.dto.RedefinirSenhaRequest;
import com.trainingapp.api.dto.RefreshRequest;
import com.trainingapp.api.dto.TokenRequest;
import com.trainingapp.api.dto.TrocarSenhaRequest;
import com.trainingapp.api.config.OpenApiConfig;
import com.trainingapp.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Cadastro, login com senha ou Google, refresh token e conta. "
		+ "Na web o refresh vai no cookie HttpOnly refresh_token; no app Android (X-Cliente: android), no corpo.")
public class AuthController {

	static final String COOKIE = "refresh_token";
	static final String CLIENTE = "X-Cliente";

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
	@Operation(summary = "Entra com e-mail e senha", description = "Devolve o access token; o refresh vai no cookie ou no corpo (Android).")
	@ApiResponse(responseCode = "401", description = "E-mail ou senha incorretos")
	@ApiResponse(responseCode = "403", description = "E-mail não confirmado ou fora da lista de permitidos")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas")
	public ResponseEntity<AcessoResponse> entrar(@Valid @RequestBody LoginRequest request, HttpServletRequest http,
			@Parameter(description = "\"android\" devolve o refresh no corpo em vez do cookie")
			@RequestHeader(name = CLIENTE, required = false) String cliente) {
		return entregar(auth.entrar(request, http.getRemoteAddr()), cliente);
	}

	@PostMapping("/google")
	@Operation(summary = "Entra com o Google (código do popup)", description = "Troca o código do fluxo em popup por tokens no Google.")
	@ApiResponse(responseCode = "403", description = "Conta Google sem e-mail verificado, ligada a outra conta ou fora da lista")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public ResponseEntity<AcessoResponse> entrarComGoogle(@Valid @RequestBody GoogleRequest request, HttpServletRequest http,
			@Parameter(description = "\"android\" devolve o refresh no corpo em vez do cookie")
			@RequestHeader(name = CLIENTE, required = false) String cliente) {
		return entregar(auth.entrarComGoogle(request.codigo(), http.getRemoteAddr()), cliente);
	}

	@PostMapping("/google/token")
	@Operation(summary = "Entra com o Google (ID token)", description = "Usado pelo app Android, que obtém o ID token pelo Credential Manager.")
	@ApiResponse(responseCode = "403", description = "Conta Google sem e-mail verificado, ligada a outra conta ou fora da lista")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public ResponseEntity<AcessoResponse> entrarComGoogleIdToken(@Valid @RequestBody GoogleTokenRequest request,
			HttpServletRequest http, @Parameter(description = "\"android\" devolve o refresh no corpo em vez do cookie")
			@RequestHeader(name = CLIENTE, required = false) String cliente) {
		return entregar(auth.entrarComGoogleIdToken(request.idToken(), http.getRemoteAddr()), cliente);
	}

	@PostMapping("/refresh")
	@Operation(summary = "Renova o access token", description = "O refresh não rotaciona; cada uso estende o prazo de 1 ano. "
			+ "Lê o cookie e, sem ele, o corpo.")
	@ApiResponse(responseCode = "401", description = "Sessão expirada ou revogada")
	public ResponseEntity<AcessoResponse> renovar(@CookieValue(name = COOKIE, required = false) String refresh,
			@Valid @RequestBody(required = false) RefreshRequest corpo) {
		if (refresh == null) {
			return ResponseEntity.ok(auth.renovar(corpo == null ? null : corpo.refresh()));
		}
		AcessoResponse acesso = auth.renovar(refresh);
		// Reenvia o cookie com prazo novo: o navegador o apagaria no fim do prazo original.
		return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(refresh, AuthService.REFRESH_VALIDADE).toString()).body(acesso);
	}

	@PostMapping("/sair")
	@Operation(summary = "Sai deste aparelho", description = "Revoga o refresh token e apaga o cookie.")
	@ApiResponse(responseCode = "204", description = "Saiu")
	public ResponseEntity<Void> sair(@CookieValue(name = COOKIE, required = false) String refresh,
			@Valid @RequestBody(required = false) RefreshRequest corpo) {
		auth.sair(refresh != null ? refresh : corpo == null ? null : corpo.refresh());
		return semCookie();
	}

	@PostMapping("/sair-todos")
	@Operation(summary = "Sai de todos os aparelhos", description = "Revoga todos os refresh tokens do usuário.")
	@ApiResponse(responseCode = "204", description = "Saiu de todos")
	@SecurityRequirement(name = OpenApiConfig.BEARER)
	public ResponseEntity<Void> sairDeTodos() {
		auth.sairDeTodosOsAparelhos();
		return semCookie();
	}

	@PostMapping("/esqueci-senha")
	@ResponseStatus(HttpStatus.ACCEPTED)
	@Operation(summary = "Pede o link para redefinir a senha", description = "Responde 202 exista ou não a conta.")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas deste IP")
	public void esqueciSenha(@Valid @RequestBody EmailRequest request, HttpServletRequest http) {
		auth.esqueciSenha(request.email(), http.getRemoteAddr());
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
	public void trocarSenha(@Valid @RequestBody TrocarSenhaRequest request,
			@CookieValue(name = COOKIE, required = false) String refresh) {
		auth.trocarSenha(request.senhaAtual(), request.novaSenha(), refresh != null ? refresh : request.refresh());
	}

	@PostMapping("/excluir-conta")
	@Operation(summary = "Exclui a conta e todos os dados", description = "Exige a senha ou um novo login Google da mesma conta. "
			+ "Não tem volta.")
	@ApiResponse(responseCode = "204", description = "Conta excluída")
	@ApiResponse(responseCode = "403", description = "Conta Google diferente da ligada à conta")
	@ApiResponse(responseCode = "422", description = "Senha incorreta ou nenhuma confirmação enviada")
	@ApiResponse(responseCode = "429", description = "Muitas tentativas")
	@SecurityRequirement(name = OpenApiConfig.BEARER)
	public ResponseEntity<Void> excluirConta(@Valid @RequestBody ExcluirContaRequest request) {
		auth.excluirConta(request.senha(), request.codigo(), request.idToken());
		return semCookie();
	}

	private ResponseEntity<AcessoResponse> entregar(AuthService.Login login, String cliente) {
		if ("android".equalsIgnoreCase(cliente)) {
			return ResponseEntity.ok(login.acesso().comRefresh(login.refresh()));
		}
		return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(login.refresh(), AuthService.REFRESH_VALIDADE).toString())
				.body(login.acesso());
	}

	private ResponseEntity<Void> semCookie() {
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
	}

	private ResponseCookie cookie(String valor, Duration idade) {
		return ResponseCookie.from(COOKIE, valor).httpOnly(true).secure(props.cookieSeguro()).sameSite("Strict")
				.path("/api/auth").maxAge(idade).build();
	}
}
