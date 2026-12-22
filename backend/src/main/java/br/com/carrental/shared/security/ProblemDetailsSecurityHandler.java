package br.com.carrental.shared.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * Traduz falhas de autenticação (401), permissão (403) e CSRF (403) do Spring Security
 * para o mesmo formato Problem Details (RFC 9457) usado no {@code GlobalExceptionHandler}.
 */
@Component
public class ProblemDetailsSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final String MSG_NAO_AUTENTICADO = "Faça login para continuar.";
    private static final String MSG_SEM_PERMISSAO = "Você não tem permissão para acessar este recurso.";
    private static final String MSG_CSRF_INVALIDO = "Sessão de segurança expirada. Recarregue a página.";

    private final ObjectMapper objectMapper;

    public ProblemDetailsSecurityHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        escreverProblema(response, HttpStatus.UNAUTHORIZED, MSG_NAO_AUTENTICADO);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        String detalhe = accessDeniedException instanceof CsrfException
                ? MSG_CSRF_INVALIDO
                : MSG_SEM_PERMISSAO;
        escreverProblema(response, HttpStatus.FORBIDDEN, detalhe);
    }

    private void escreverProblema(HttpServletResponse response, HttpStatus status, String detalhe) throws IOException {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), problema);
    }
}
