package br.com.karter.usuario.dto;

import br.com.karter.shared.validation.MaximoBytesUtf8;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados para redefinição de senha de um usuário por um administrador. */
public record RedefinirSenhaRequest(

        @Schema(example = "novaSenha123")
        @NotBlank(message = "Informe a nova senha.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        @MaximoBytesUtf8(max = 72, message = "A senha deve ter no máximo 72 bytes.")
        String novaSenha) {
}
