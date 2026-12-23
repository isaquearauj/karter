package br.com.karter.indicador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.karter.financeiro.LancamentoService;
import br.com.karter.financeiro.LancamentoService.SerieMensalFinanceira;
import br.com.karter.financeiro.dto.ResumoFinanceiroResponse;
import br.com.karter.indicador.dto.IndicadoresResponse;
import br.com.karter.locacao.LocacaoService;
import br.com.karter.locacao.LocacaoService.ResumoLocacoes;
import br.com.karter.shared.exception.DadosInvalidosException;
import br.com.karter.veiculo.VeiculoService;
import br.com.karter.veiculo.dto.DisponibilidadeResumoResponse;

@ExtendWith(MockitoExtension.class)
class IndicadorServiceTest {

    @Mock
    private VeiculoService veiculoService;

    @Mock
    private LocacaoService locacaoService;

    @Mock
    private LancamentoService lancamentoService;

    @InjectMocks
    private IndicadorService service;

    @Test
    void consultarCalculaTaxaDeOcupacaoEAgregaFrotaLocacoesEFinanceiro() {
        LocalDate inicio = LocalDate.of(2026, 11, 1);
        LocalDate fim = LocalDate.of(2026, 11, 30);

        when(veiculoService.consultarResumoDisponibilidade(null))
                .thenReturn(new DisponibilidadeResumoResponse(12, 7, 3, 2));
        when(locacaoService.consultarResumoIndicadores(inicio, fim))
                .thenReturn(new ResumoLocacoes(3, 1, 7, 10));
        when(lancamentoService.resumo(null, inicio, fim))
                .thenReturn(new ResumoFinanceiroResponse(
                        new BigDecimal("5400.00"),
                        new BigDecimal("1800.00"),
                        new BigDecimal("3600.00")));
        when(lancamentoService.serieUltimosSeisMeses(YearMonth.of(2026, 11)))
                .thenReturn(List.of(
                        new SerieMensalFinanceira(YearMonth.of(2026, 6), new BigDecimal("2000.00"), new BigDecimal("1000.00")),
                        new SerieMensalFinanceira(YearMonth.of(2026, 7), new BigDecimal("2500.00"), new BigDecimal("1100.00")),
                        new SerieMensalFinanceira(YearMonth.of(2026, 8), new BigDecimal("2800.00"), new BigDecimal("1200.00")),
                        new SerieMensalFinanceira(YearMonth.of(2026, 9), new BigDecimal("3100.00"), new BigDecimal("1400.00")),
                        new SerieMensalFinanceira(YearMonth.of(2026, 10), new BigDecimal("4000.00"), new BigDecimal("1500.00")),
                        new SerieMensalFinanceira(YearMonth.of(2026, 11), new BigDecimal("5400.00"), new BigDecimal("1800.00"))));

        IndicadoresResponse resposta = service.consultar(inicio, fim);

        assertThat(resposta.dataInicio()).isEqualTo(inicio);
        assertThat(resposta.dataFim()).isEqualTo(fim);
        assertThat(resposta.frota().total()).isEqualTo(12);
        assertThat(resposta.frota().alugados()).isEqualTo(3);
        assertThat(resposta.frota().taxaOcupacao()).isEqualByComparingTo("25.0");
        assertThat(resposta.locacoes().abertas()).isEqualTo(3);
        assertThat(resposta.locacoes().atrasadas()).isEqualTo(1);
        assertThat(resposta.locacoes().finalizadasNoPeriodo()).isEqualTo(7);
        assertThat(resposta.locacoes().registradasNoPeriodo()).isEqualTo(10);
        assertThat(resposta.financeiro().receitas()).isEqualByComparingTo("5400.00");
        assertThat(resposta.financeiro().despesas()).isEqualByComparingTo("1800.00");
        assertThat(resposta.financeiro().saldo()).isEqualByComparingTo("3600.00");
        assertThat(resposta.receitasDespesasMensais()).hasSize(6);
        assertThat(resposta.receitasDespesasMensais().getFirst().mes()).isEqualTo("2026-06");
        assertThat(resposta.receitasDespesasMensais().getLast().mes()).isEqualTo("2026-11");
    }

    @Test
    void consultarRetornaTaxaDeOcupacaoZeroQuandoFrotaVazia() {
        LocalDate inicio = LocalDate.of(2026, 11, 1);
        LocalDate fim = LocalDate.of(2026, 11, 30);

        when(veiculoService.consultarResumoDisponibilidade(null))
                .thenReturn(new DisponibilidadeResumoResponse(0, 0, 0, 0));
        when(locacaoService.consultarResumoIndicadores(inicio, fim))
                .thenReturn(new ResumoLocacoes(0, 0, 0, 0));
        when(lancamentoService.resumo(null, inicio, fim))
                .thenReturn(new ResumoFinanceiroResponse(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
        when(lancamentoService.serieUltimosSeisMeses(YearMonth.of(2026, 11))).thenReturn(List.of());

        IndicadoresResponse resposta = service.consultar(inicio, fim);

        assertThat(resposta.frota().taxaOcupacao()).isEqualByComparingTo("0.0");
    }

    @Test
    void consultarConsideraTodosOsPeriodosQuandoDatasNaoInformadas() {
        LocalDate hoje = LocalDate.now();

        when(veiculoService.consultarResumoDisponibilidade(null))
                .thenReturn(new DisponibilidadeResumoResponse(4, 2, 2, 0));
        when(locacaoService.consultarResumoIndicadores(null, null))
                .thenReturn(new ResumoLocacoes(2, 0, 5, 8));
        when(lancamentoService.resumo(null, null, null))
                .thenReturn(new ResumoFinanceiroResponse(
                        new BigDecimal("4000.00"), new BigDecimal("1200.00"), new BigDecimal("2800.00")));
        when(lancamentoService.serieUltimosSeisMeses(YearMonth.from(hoje))).thenReturn(List.of());

        IndicadoresResponse resposta = service.consultar(null, null);

        assertThat(resposta.dataInicio()).isNull();
        assertThat(resposta.dataFim()).isNull();
        assertThat(resposta.frota().taxaOcupacao()).isEqualByComparingTo("50.0");
        assertThat(resposta.financeiro().saldo()).isEqualByComparingTo("2800.00");
    }

    @Test
    void consultarRejeitaDataFinalAnteriorAInicial() {
        LocalDate inicio = LocalDate.of(2026, 11, 20);
        LocalDate fim = LocalDate.of(2026, 11, 10);

        assertThatThrownBy(() -> service.consultar(inicio, fim))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("data final");

        verify(veiculoService, never()).consultarResumoDisponibilidade(any());
        verify(locacaoService, never()).consultarResumoIndicadores(any(), any());
        verify(lancamentoService, never()).resumo(any(), any(), any());
    }
}
