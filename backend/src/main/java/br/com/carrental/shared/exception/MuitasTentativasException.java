package br.com.carrental.shared.exception;

import org.springframework.http.HttpStatus;

/** Limite de tentativas excedido (ex.: bloqueio temporário de login por força bruta). */
public class MuitasTentativasException extends ApiException {

    public MuitasTentativasException(String mensagem) {
        super(HttpStatus.TOO_MANY_REQUESTS, mensagem);
    }
}
