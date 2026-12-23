package br.com.karter.financeiro.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.karter.financeiro.CategoriaLancamento;
import br.com.karter.financeiro.TipoLancamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record LancamentoRequest(
        @Schema(example = "DESPESA")
        @NotNull(message = "Informe o tipo do lançamento.")
        TipoLancamento tipo,

        @Schema(example = "MANUTENCAO")
        @NotNull(message = "Informe a categoria.")
        CategoriaLancamento categoria,

        @Schema(example = "Troca de óleo e filtro — Chevrolet Onix")
        @NotBlank(message = "Informe a descrição.")
        @Size(max = 200, message = "A descrição deve ter no máximo 200 caracteres.")
        String descricao,

        @Schema(example = "280.00")
        @NotNull(message = "Informe o valor.")
        @Positive(message = "O valor deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O valor deve ter no máximo duas casas decimais.")
        BigDecimal valor,

        @Schema(example = "2026-11-30")
        @NotNull(message = "Informe a data.")
        LocalDate data) {
}
