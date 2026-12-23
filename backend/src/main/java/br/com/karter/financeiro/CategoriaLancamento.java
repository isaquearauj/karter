package br.com.karter.financeiro;

public enum CategoriaLancamento {
    LOCACAO(TipoLancamento.RECEITA),
    MULTA(TipoLancamento.RECEITA),
    OUTRAS_RECEITAS(TipoLancamento.RECEITA),
    MANUTENCAO(TipoLancamento.DESPESA),
    SEGURO(TipoLancamento.DESPESA),
    COMBUSTIVEL(TipoLancamento.DESPESA),
    LIMPEZA(TipoLancamento.DESPESA),
    IMPOSTO(TipoLancamento.DESPESA),
    OUTRAS_DESPESAS(TipoLancamento.DESPESA);

    private final TipoLancamento tipo;

    CategoriaLancamento(TipoLancamento tipo) {
        this.tipo = tipo;
    }

    public TipoLancamento getTipo() {
        return tipo;
    }

    public boolean pertenceAoTipo(TipoLancamento tipoInformado) {
        return this.tipo == tipoInformado;
    }
}
