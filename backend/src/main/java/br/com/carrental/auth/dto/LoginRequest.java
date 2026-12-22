package br.com.carrental.auth.dto;

import br.com.carrental.shared.validation.MaximoBytesUtf8;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Credenciais para autenticação por sessão. */
public record LoginRequest(

        @Schema(example = "admin@karter.dev")
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "E-mail inválido.")
        @Size(max = 160, message = "O e-mail deve ter no máximo 160 caracteres.")
        String email,

        @Schema(example = "karter123")
        @NotBlank(message = "Informe a senha.")
        @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres.")
        @MaximoBytesUtf8(max = 72, message = "A senha deve ter no máximo 72 bytes.")
        String senha) {

    public LoginRequest {
        email = email != null ? email.trim() : null;
    }
}
