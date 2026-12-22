package br.com.carrental.shared.security;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Garante que um usuário desativado ou com perfil/senha alterados por um administrador
 * perca imediatamente o acesso na próxima requisição, sem depender de estado em memória.
 * Só valida sessões reais ({@link UsuarioAutenticado}), preservando autenticações sintéticas de teste.
 */
class ValidacaoSessaoFilter extends OncePerRequestFilter {

    private final VerificadorSessaoUsuario verificador;
    private final boolean cookieSecure;
    private final String sessionCookieName;

    ValidacaoSessaoFilter(VerificadorSessaoUsuario verificador, boolean cookieSecure, String sessionCookieName) {
        this.verificador = verificador;
        this.cookieSecure = cookieSecure;
        this.sessionCookieName = sessionCookieName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null
                && autenticacao.isAuthenticated()
                && autenticacao.getPrincipal() instanceof UsuarioAutenticado principal
                && !verificador.sessaoValida(principal.id(), principal.versaoSessao())) {
            SecurityContextHolder.clearContext();
            HttpSession sessao = request.getSession(false);
            if (sessao != null) {
                sessao.invalidate();
            }
            ResponseCookie limparCookie = ResponseCookie.from(sessionCookieName, "")
                    .path("/")
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .sameSite("Lax")
                    .maxAge(0)
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, limparCookie.toString());
        }
        filterChain.doFilter(request, response);
    }
}
