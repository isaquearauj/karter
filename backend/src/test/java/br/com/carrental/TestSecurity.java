package br.com.carrental;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

import jakarta.servlet.http.Cookie;

/**
 * Utilitário de teste para enviar o token CSRF no formato real da aplicação SPA
 * (cookie {@code XSRF-TOKEN} + cabeçalho {@code X-XSRF-TOKEN}), sem usar
 * {@code SecurityMockMvcRequestPostProcessors.csrf()}, que substitui o
 * {@code CookieCsrfTokenRepository} do contexto compartilhado por {@code HttpSessionCsrfTokenRepository}.
 */
public final class TestSecurity {

    private static final String TOKEN = "test-csrf-token";

    private TestSecurity() {
    }

    public static RequestPostProcessor csrfCookie() {
        return request -> {
            request.setCookies(new Cookie("XSRF-TOKEN", TOKEN));
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}
