package br.com.carrental.shared.exception;

import org.springframework.http.HttpStatus;

/** Ausência de sessão válida ou credenciais inválidas. */
public class NaoAutenticadoException extends ApiException {

    public NaoAutenticadoException(String mensagem) {
        super(HttpStatus.UNAUTHORIZED, mensagem);
    }
}
