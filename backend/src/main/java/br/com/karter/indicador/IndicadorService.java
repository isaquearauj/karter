package br.com.karter.indicador;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.karter.financeiro.LancamentoService;
import br.com.karter.financeiro.dto.ResumoFinanceiroResponse;
import br.com.karter.indicador.dto.IndicadoresResponse;
import br.com.karter.indicador.dto.IndicadoresResponse.FinanceiroIndicadores;
import br.com.karter.indicador.dto.IndicadoresResponse.FrotaIndicadores;
import br.com.karter.indicador.dto.IndicadoresResponse.LocacoesIndicadores;
import br.com.karter.indicador.dto.IndicadoresResponse.SerieMensalItem;
import br.com.karter.locacao.LocacaoService;
import br.com.karter.shared.exception.DadosInvalidosException;
import br.com.karter.veiculo.VeiculoService;
import br.com.karter.veiculo.dto.DisponibilidadeResumoResponse;

@Service
@Transactional(readOnly = true)
public class IndicadorService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final VeiculoService veiculoService;
    private final LocacaoService locacaoService;
    private final LancamentoService lancamentoService;

    public IndicadorService(
            VeiculoService veiculoService,
            LocacaoService locacaoService,
            LancamentoService lancamentoService) {
        this.veiculoService = veiculoService;
        this.locacaoService = locacaoService;
        this.lancamentoService = lancamentoService;
    }

    public IndicadoresResponse consultar(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new DadosInvalidosException("A data final não pode ser anterior à data inicial.");
        }

        DisponibilidadeResumoResponse disponibilidade = veiculoService.consultarResumoDisponibilidade(null);
        BigDecimal taxaOcupacao = calcularTaxaOcupacao(disponibilidade.alugados(), disponibilidade.total());
        FrotaIndicadores frota = new FrotaIndicadores(
                disponibilidade.total(),
                disponibilidade.disponiveis(),
                disponibilidade.alugados(),
                disponibilidade.emManutencao(),
                taxaOcupacao);

        LocacaoService.ResumoLocacoes resumoLocacoes = locacaoService.consultarResumoIndicadores(dataInicio, dataFim);
        LocacoesIndicadores locacoes = new LocacoesIndicadores(
                resumoLocacoes.abertas(),
                resumoLocacoes.atrasadas(),
                resumoLocacoes.finalizadasNoPeriodo(),
                resumoLocacoes.registradasNoPeriodo());

        ResumoFinanceiroResponse resumoFinanceiro = lancamentoService.resumo(null, dataInicio, dataFim);
        FinanceiroIndicadores financeiro = new FinanceiroIndicadores(
                resumoFinanceiro.totalReceitas(),
                resumoFinanceiro.totalDespesas(),
                resumoFinanceiro.saldo());

        LocalDate referenciaGrafico = dataFim != null ? dataFim : LocalDate.now();
        List<SerieMensalItem> serieMensal = lancamentoService.serieUltimosSeisMeses(YearMonth.from(referenciaGrafico))
                .stream()
                .map(item -> new SerieMensalItem(item.mes().toString(), item.receitas(), item.despesas()))
                .toList();

        return new IndicadoresResponse(dataInicio, dataFim, frota, locacoes, financeiro, serieMensal);
    }

    private static BigDecimal calcularTaxaOcupacao(long alugados, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(alugados)
                .multiply(CEM)
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }
}
