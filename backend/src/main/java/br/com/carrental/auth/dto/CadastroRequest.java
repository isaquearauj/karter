package br.com.carrental.auth.dto;

import br.com.carrental.shared.validation.MaximoBytesUtf8;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados de entrada para auto-cadastro de uma nova conta de funcionário. */
public record CadastroRequest(

        @Schema(example = "Carlos Souza")
        @NotBlank(message = "Informe o nome.")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
        String nome,

        @Schema(example = "carlos@karter.dev")
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "E-mail inválido.")
        @Size(max = 160, message = "O e-mail deve ter no máximo 160 caracteres.")
        String email,

        @Schema(example = "senhaSegura123")
        @NotBlank(message = "Informe a senha.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        @MaximoBytesUtf8(max = 72, message = "A senha deve ter no máximo 72 bytes.")
        String senha) {

    public CadastroRequest {
        email = email != null ? email.trim() : null;
    }
}
