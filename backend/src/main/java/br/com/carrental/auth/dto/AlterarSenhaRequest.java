package br.com.carrental.auth.dto;

import br.com.carrental.shared.validation.MaximoBytesUtf8;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados para troca da própria senha pelo usuário autenticado. */
public record AlterarSenhaRequest(

        @Schema(example = "karter123")
        @NotBlank(message = "Informe a senha atual.")
        @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres.")
        @MaximoBytesUtf8(max = 72, message = "A senha deve ter no máximo 72 bytes.")
        String senhaAtual,

        @Schema(example = "novaSenha123")
        @NotBlank(message = "Informe a nova senha.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        @MaximoBytesUtf8(max = 72, message = "A senha deve ter no máximo 72 bytes.")
        String novaSenha) {
}
