package br.com.karter.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.karter.financeiro.dto.LancamentoRequest;
import br.com.karter.financeiro.dto.LancamentoResponse;
import br.com.karter.financeiro.dto.ResumoFinanceiroResponse;
import br.com.karter.locacao.Locacao;
import br.com.karter.shared.exception.ConflitoException;
import br.com.karter.shared.exception.DadosInvalidosException;
import br.com.karter.shared.exception.RecursoNaoEncontradoException;

@Service
@Transactional(readOnly = true)
public class LancamentoService {

    private static final int TAMANHO_MAXIMO_DESCRICAO = 200;

    private final LancamentoRepository repository;

    public LancamentoService(LancamentoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public LancamentoResponse registrar(LancamentoRequest request) {
        if (!request.categoria().pertenceAoTipo(request.tipo())) {
            throw new DadosInvalidosException("A categoria selecionada não corresponde ao tipo do lançamento.");
        }

        Lancamento lancamento = new Lancamento(
                request.tipo(),
                request.categoria(),
                request.descricao().trim(),
                request.valor(),
                request.data());

        return LancamentoResponse.de(repository.save(lancamento));
    }

    @Transactional
    public Lancamento registrarReceitaDeLocacao(Locacao locacao) {
        String prefixo = locacao.getId() != null ? "Locação #" + locacao.getId() : "Locação";
        String descricaoCompleta = prefixo + " — " + locacao.getVeiculo().getModelo()
                + " (" + locacao.getVeiculo().getPlaca() + ")";
        String descricao = descricaoCompleta.length() > TAMANHO_MAXIMO_DESCRICAO
                ? descricaoCompleta.substring(0, TAMANHO_MAXIMO_DESCRICAO)
                : descricaoCompleta;

        Lancamento receita = new Lancamento(
                TipoLancamento.RECEITA,
                CategoriaLancamento.LOCACAO,
                descricao,
                locacao.getValorFinal(),
                locacao.getDataDevolucao(),
                locacao);

        return repository.save(receita);
    }

    public Page<LancamentoResponse> listar(
            TipoLancamento tipo,
            LocalDate dataInicio,
            LocalDate dataFim,
            Pageable pageable) {
        validarPeriodo(dataInicio, dataFim);
        return repository.filtrar(tipo, dataInicio, dataFim, pageable).map(LancamentoResponse::de);
    }

    public ResumoFinanceiroResponse resumo(
            TipoLancamento tipo,
            LocalDate dataInicio,
            LocalDate dataFim) {
        validarPeriodo(dataInicio, dataFim);

        BigDecimal totalReceitas = tipo == TipoLancamento.DESPESA
                ? BigDecimal.ZERO
                : valorOuZero(repository.somarPorTipoEPeriodo(TipoLancamento.RECEITA, dataInicio, dataFim));
        BigDecimal totalDespesas = tipo == TipoLancamento.RECEITA
                ? BigDecimal.ZERO
                : valorOuZero(repository.somarPorTipoEPeriodo(TipoLancamento.DESPESA, dataInicio, dataFim));
        BigDecimal saldo = totalReceitas.subtract(totalDespesas);

        return new ResumoFinanceiroResponse(totalReceitas, totalDespesas, saldo);
    }

    public List<SerieMensalFinanceira> serieUltimosSeisMeses(YearMonth mesFinal) {
        YearMonth mesInicial = mesFinal.minusMonths(5);
        LocalDate inicio = mesInicial.atDay(1);
        LocalDate fim = mesFinal.atEndOfMonth();

        Map<YearMonth, BigDecimal> receitasPorMes = new HashMap<>();
        Map<YearMonth, BigDecimal> despesasPorMes = new HashMap<>();

        for (LancamentoRepository.SomaMensalPorTipo item : repository.somarPorMesETipo(inicio, fim)) {
            YearMonth ym = YearMonth.of(item.getAno(), item.getMes());
            BigDecimal total = valorOuZero(item.getTotal());
            if (item.getTipo() == TipoLancamento.RECEITA) {
                receitasPorMes.put(ym, total);
            } else {
                despesasPorMes.put(ym, total);
            }
        }

        List<SerieMensalFinanceira> serie = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) {
            YearMonth mes = mesInicial.plusMonths(i);
            serie.add(new SerieMensalFinanceira(
                    mes,
                    receitasPorMes.getOrDefault(mes, BigDecimal.ZERO),
                    despesasPorMes.getOrDefault(mes, BigDecimal.ZERO)));
        }
        return serie;
    }

    public record SerieMensalFinanceira(
            YearMonth mes,
            BigDecimal receitas,
            BigDecimal despesas) {
    }

    @Transactional
    public void excluir(Long id) {
        Lancamento lancamento = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento não encontrado."));

        if (lancamento.isAutomatico()) {
            throw new ConflitoException("Lançamentos gerados automaticamente por locação não podem ser excluídos.");
        }

        repository.delete(lancamento);
    }

    private static void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new DadosInvalidosException("A data final não pode ser anterior à data inicial.");
        }
    }

    private static BigDecimal valorOuZero(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }
}
