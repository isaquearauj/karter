package br.com.carrental.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.carrental.auth.dto.AlterarSenhaRequest;
import br.com.carrental.auth.dto.CadastroRequest;
import br.com.carrental.auth.dto.LoginRequest;
import br.com.carrental.auth.dto.UsuarioLogadoResponse;
import br.com.carrental.shared.exception.NaoAutenticadoException;
import br.com.carrental.shared.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthService service;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;
    private final boolean cookieSecure;
    private final String sessionCookieName;

    public AuthController(
            AuthService service,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository,
            @Value("${app.security.cookie-secure:false}") boolean cookieSecure,
            @Value("${server.servlet.session.cookie.name:JSESSIONID}") String sessionCookieName) {
        this.service = service;
        this.securityContextRepository = securityContextRepository;
        this.csrfTokenRepository = csrfTokenRepository;
        this.cookieSecure = cookieSecure;
        this.sessionCookieName = sessionCookieName;
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica um usuário e inicia a sessão")
    public UsuarioLogadoResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        var resultado = service.autenticar(request);
        iniciarSessaoAutenticada(resultado.principal(), httpRequest, httpResponse);
        return resultado.usuario();
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma nova conta de funcionário e inicia a sessão")
    public UsuarioLogadoResponse cadastrar(
            @Valid @RequestBody CadastroRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        var resultado = service.cadastrar(request);
        iniciarSessaoAutenticada(resultado.principal(), httpRequest, httpResponse);
        return resultado.usuario();
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Encerra a sessão atual e remove o cookie de sessão")
    public void logout(
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        new SecurityContextLogoutHandler().logout(httpRequest, httpResponse, authentication);
        ResponseCookie limparCookie = ResponseCookie.from(sessionCookieName, "")
                .path("/")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .maxAge(0)
                .build();
        httpResponse.addHeader(HttpHeaders.SET_COOKIE, limparCookie.toString());
        // Rotaciona o token CSRF no logout, invalidando o anterior e preparando o próximo login.
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(httpRequest), httpRequest, httpResponse);
    }

    @GetMapping("/me")
    @Operation(summary = "Retorna o usuário autenticado na sessão atual")
    public UsuarioLogadoResponse me(Authentication authentication) {
        UsuarioAutenticado principal = exigirPrincipal(authentication);
        return service.obterUsuarioLogado(principal.id());
    }

    @PatchMapping("/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Altera a senha do próprio usuário autenticado")
    public void alterarSenha(
            @Valid @RequestBody AlterarSenhaRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        UsuarioAutenticado principal = exigirPrincipal(authentication);
        UsuarioAutenticado atualizado = service.alterarPropriaSenha(principal.id(), request);
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        salvarAutenticacaoNaSessao(atualizado, httpRequest, httpResponse);
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(httpRequest), httpRequest, httpResponse);
    }

    private void iniciarSessaoAutenticada(
            UsuarioAutenticado principal,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        // Troca o ID da sessão quando já existe uma para mitigar session fixation.
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        } else {
            httpRequest.getSession(true);
        }

        salvarAutenticacaoNaSessao(principal, httpRequest, httpResponse);
        // Rotaciona o token CSRF imediatamente na resposta para evitar fixação de token.
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(httpRequest), httpRequest, httpResponse);
    }

    private void salvarAutenticacaoNaSessao(
            UsuarioAutenticado principal,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        Authentication autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.authorities());
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacao);
        SecurityContextHolder.setContext(contexto);
        securityContextRepository.saveContext(contexto, httpRequest, httpResponse);
    }

    private static UsuarioAutenticado exigirPrincipal(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UsuarioAutenticado principal)) {
            throw new NaoAutenticadoException("Faça login para continuar.");
        }
        return principal;
    }
}
