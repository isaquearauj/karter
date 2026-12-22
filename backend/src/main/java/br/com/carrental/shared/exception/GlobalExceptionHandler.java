package br.com.carrental.shared.exception;

import java.util.List;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Único ponto de tradução de exceções para respostas HTTP (RFC 9457, Problem Details).
 * Controllers e services não montam respostas de erro: apenas lançam exceções.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ErroDeCampo(String campo, String mensagem) {
    }

    @ExceptionHandler(CampoInvalidoException.class)
    ProblemDetail tratarCampoInvalido(CampoInvalidoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        problema.setProperty("erros", List.of(new ErroDeCampo(ex.getCampo(), ex.getMensagemCampo())));
        return problema;
    }

    @ExceptionHandler(ApiException.class)
    ProblemDetail tratarApiException(ApiException ex) {
        return ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
    }

    /** Deixa exceções de segurança seguirem para o AuthenticationEntryPoint/AccessDeniedHandler. */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    void repassarExcecaoDeSeguranca(RuntimeException ex) {
        throw ex;
    }

    /** Rede de segurança para constraints do banco que escaparem da validação do service. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail tratarViolacaoDeIntegridade(DataIntegrityViolationException ex) {
        String constraint = extrairNomeConstraint(ex);
        if (constraint != null) {
            log.warn("Violação de integridade no banco (constraint: {}).", constraint);
        } else {
            log.warn("Violação de integridade no banco.");
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A operação conflita com dados já existentes.");
    }

    private static String extrairNomeConstraint(Throwable ex) {
        Throwable atual = ex;
        while (atual != null) {
            if (atual instanceof ConstraintViolationException cve && cve.getConstraintName() != null) {
                return cve.getConstraintName();
            }
            atual = atual.getCause();
        }
        return null;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail tratarErroInesperado(Exception ex) {
        log.error("Erro inesperado", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro inesperado. Tente novamente.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ErroDeCampo> erros = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> new ErroDeCampo(erro.getField(), erro.getDefaultMessage()))
                .toList();

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Um ou mais campos são inválidos.");
        problema.setProperty("erros", erros);
        return ResponseEntity.badRequest().body(problema);
    }

    /** Parâmetro de URL com valor que não converte para o tipo esperado, ex.: {@code ?situacao=XYZ}. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String detalhe = ex instanceof MethodArgumentTypeMismatchException parametro
                ? "Valor inválido para o parâmetro '" + parametro.getName() + "'."
                : "Valor inválido na requisição.";
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe));
    }
}
