package br.com.karter.financeiro.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import br.com.karter.financeiro.CategoriaLancamento;
import br.com.karter.financeiro.Lancamento;
import br.com.karter.financeiro.TipoLancamento;

public record LancamentoResponse(
        Long id,
        TipoLancamento tipo,
        CategoriaLancamento categoria,
        String descricao,
        BigDecimal valor,
        LocalDate data,
        Long locacaoId,
        boolean automatico,
        Instant criadoEm,
        Instant atualizadoEm) {

    public static LancamentoResponse de(Lancamento lancamento) {
        Long locacaoId = lancamento.getLocacao() != null ? lancamento.getLocacao().getId() : null;
        return new LancamentoResponse(
                lancamento.getId(),
                lancamento.getTipo(),
                lancamento.getCategoria(),
                lancamento.getDescricao(),
                lancamento.getValor(),
                lancamento.getData(),
                locacaoId,
                lancamento.isAutomatico(),
                lancamento.getCriadoEm(),
                lancamento.getAtualizadoEm());
    }
}
