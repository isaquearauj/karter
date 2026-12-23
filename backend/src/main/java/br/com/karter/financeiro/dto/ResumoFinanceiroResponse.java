package br.com.karter.financeiro.dto;

import java.math.BigDecimal;

public record ResumoFinanceiroResponse(
        BigDecimal totalReceitas,
        BigDecimal totalDespesas,
        BigDecimal saldo) {
}
