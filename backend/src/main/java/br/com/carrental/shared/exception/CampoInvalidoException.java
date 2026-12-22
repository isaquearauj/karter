package br.com.carrental.shared.exception;

import org.springframework.http.HttpStatus;

/** Erro de validação associado a um campo específico fora das anotações de Bean Validation. */
public class CampoInvalidoException extends ApiException {

    private final String campo;
    private final String mensagemCampo;

    public CampoInvalidoException(String campo, String mensagemCampo) {
        super(HttpStatus.BAD_REQUEST, "Um ou mais campos são inválidos.");
        this.campo = campo;
        this.mensagemCampo = mensagemCampo;
    }

    public String getCampo() {
        return campo;
    }

    public String getMensagemCampo() {
        return mensagemCampo;
    }
}
