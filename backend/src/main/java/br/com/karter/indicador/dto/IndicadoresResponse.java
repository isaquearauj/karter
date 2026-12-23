package br.com.karter.indicador.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record IndicadoresResponse(
        LocalDate dataInicio,
        LocalDate dataFim,
        FrotaIndicadores frota,
        LocacoesIndicadores locacoes,
        FinanceiroIndicadores financeiro,
        List<SerieMensalItem> receitasDespesasMensais) {

    public record FrotaIndicadores(
            long total,
            long disponiveis,
            long alugados,
            long emManutencao,
            BigDecimal taxaOcupacao) {
    }

    public record LocacoesIndicadores(
            long abertas,
            long atrasadas,
            long finalizadasNoPeriodo,
            long registradasNoPeriodo) {
    }

    public record FinanceiroIndicadores(
            BigDecimal receitas,
            BigDecimal despesas,
            BigDecimal saldo) {
    }

    public record SerieMensalItem(
            String mes,
            BigDecimal receitas,
            BigDecimal despesas) {
    }
}
