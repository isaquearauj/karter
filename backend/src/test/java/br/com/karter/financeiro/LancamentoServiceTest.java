package br.com.karter.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import br.com.karter.cliente.Cliente;
import br.com.karter.financeiro.dto.LancamentoRequest;
import br.com.karter.financeiro.dto.LancamentoResponse;
import br.com.karter.financeiro.dto.ResumoFinanceiroResponse;
import br.com.karter.locacao.Locacao;
import br.com.karter.locacao.StatusLocacao;
import br.com.karter.shared.exception.ConflitoException;
import br.com.karter.shared.exception.DadosInvalidosException;
import br.com.karter.shared.exception.RecursoNaoEncontradoException;
import br.com.karter.veiculo.CategoriaVeiculo;
import br.com.karter.veiculo.SituacaoVeiculo;
import br.com.karter.veiculo.Veiculo;

@ExtendWith(MockitoExtension.class)
class LancamentoServiceTest {

    @Mock
    private LancamentoRepository repository;

    @InjectMocks
    private LancamentoService service;

    @Test
    void registrarSalvaLancamentoManualENormalizaDescricao() {
        LocalDate data = LocalDate.of(2026, 11, 25);
        LancamentoRequest request = new LancamentoRequest(
                TipoLancamento.DESPESA,
                CategoriaLancamento.MANUTENCAO,
                "  Troca de pastilhas de freio  ",
                new BigDecimal("350.00"),
                data);

        when(repository.save(any(Lancamento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        LancamentoResponse resposta = service.registrar(request);

        ArgumentCaptor<Lancamento> salvo = ArgumentCaptor.forClass(Lancamento.class);
        verify(repository).save(salvo.capture());

        Lancamento lancamento = salvo.getValue();
        assertThat(lancamento.getTipo()).isEqualTo(TipoLancamento.DESPESA);
        assertThat(lancamento.getCategoria()).isEqualTo(CategoriaLancamento.MANUTENCAO);
        assertThat(lancamento.getDescricao()).isEqualTo("Troca de pastilhas de freio");
        assertThat(lancamento.getValor()).isEqualByComparingTo("350.00");
        assertThat(lancamento.getData()).isEqualTo(data);
        assertThat(lancamento.isAutomatico()).isFalse();

        assertThat(resposta.descricao()).isEqualTo("Troca de pastilhas de freio");
        assertThat(resposta.automatico()).isFalse();
        assertThat(resposta.locacaoId()).isNull();
    }

    @Test
    void registrarRejeitaCategoriaDeDespesaParaReceita() {
        LancamentoRequest request = new LancamentoRequest(
                TipoLancamento.RECEITA,
                CategoriaLancamento.MANUTENCAO,
                "Descrição qualquer",
                new BigDecimal("100.00"),
                LocalDate.of(2026, 11, 25));

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("categoria");

        verify(repository, never()).save(any());
    }

    @Test
    void registrarRejeitaCategoriaDeReceitaParaDespesa() {
        LancamentoRequest request = new LancamentoRequest(
                TipoLancamento.DESPESA,
                CategoriaLancamento.LOCACAO,
                "Descrição qualquer",
                new BigDecimal("100.00"),
                LocalDate.of(2026, 11, 25));

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("categoria");

        verify(repository, never()).save(any());
    }

    @Test
    void registrarReceitaDeLocacaoCriaLancamentoVinculadoALocacao() {
        Cliente cliente = new Cliente("Maria da Silva", "52998224725", "maria@exemplo.com", "34999990000");
        Veiculo veiculo = new Veiculo("BRA2E19", "Renault Kwid 1.0 Zen", CategoriaVeiculo.ECONOMICO,
                new BigDecimal("120.00"), SituacaoVeiculo.DISPONIVEL);
        Locacao locacao = new Locacao(cliente, veiculo,
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 14),
                new BigDecimal("120.00"), new BigDecimal("480.00"), StatusLocacao.ABERTA);
        locacao.devolver(LocalDate.of(2026, 11, 14), new BigDecimal("480.00"));

        when(repository.save(any(Lancamento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Lancamento receita = service.registrarReceitaDeLocacao(locacao);

        ArgumentCaptor<Lancamento> salvo = ArgumentCaptor.forClass(Lancamento.class);
        verify(repository).save(salvo.capture());

        assertThat(receita.getTipo()).isEqualTo(TipoLancamento.RECEITA);
        assertThat(receita.getCategoria()).isEqualTo(CategoriaLancamento.LOCACAO);
        assertThat(receita.getValor()).isEqualByComparingTo("480.00");
        assertThat(receita.getData()).isEqualTo(LocalDate.of(2026, 11, 14));
        assertThat(receita.getLocacao()).isSameAs(locacao);
        assertThat(receita.isAutomatico()).isTrue();
        assertThat(receita.getDescricao()).contains("Renault Kwid 1.0 Zen").contains("BRA2E19");
    }

    @Test
    void listarRejeitaDataFinalAnteriorAInicial() {
        LocalDate inicio = LocalDate.of(2026, 11, 20);
        LocalDate fim = LocalDate.of(2026, 11, 10);

        assertThatThrownBy(() -> service.listar(null, inicio, fim, PageRequest.of(0, 20)))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("data final");

        verify(repository, never()).filtrar(any(), any(), any(), any());
    }

    @Test
    void resumoCalculaReceitasDespesasESaldo() {
        LocalDate inicio = LocalDate.of(2026, 11, 1);
        LocalDate fim = LocalDate.of(2026, 11, 30);

        when(repository.somarPorTipoEPeriodo(TipoLancamento.RECEITA, inicio, fim))
                .thenReturn(new BigDecimal("3500.00"));
        when(repository.somarPorTipoEPeriodo(TipoLancamento.DESPESA, inicio, fim))
                .thenReturn(new BigDecimal("1250.50"));

        ResumoFinanceiroResponse resumo = service.resumo(null, inicio, fim);

        assertThat(resumo.totalReceitas()).isEqualByComparingTo("3500.00");
        assertThat(resumo.totalDespesas()).isEqualByComparingTo("1250.50");
        assertThat(resumo.saldo()).isEqualByComparingTo("2249.50");
    }

    @Test
    void resumoComFiltroDeTipoZeraTipoOposto() {
        LocalDate inicio = LocalDate.of(2026, 11, 1);
        LocalDate fim = LocalDate.of(2026, 11, 30);

        when(repository.somarPorTipoEPeriodo(TipoLancamento.DESPESA, inicio, fim))
                .thenReturn(new BigDecimal("800.00"));

        ResumoFinanceiroResponse resumo = service.resumo(TipoLancamento.DESPESA, inicio, fim);

        assertThat(resumo.totalReceitas()).isEqualByComparingTo("0.00");
        assertThat(resumo.totalDespesas()).isEqualByComparingTo("800.00");
        assertThat(resumo.saldo()).isEqualByComparingTo("-800.00");
        verify(repository, never()).somarPorTipoEPeriodo(TipoLancamento.RECEITA, inicio, fim);
    }

    @Test
    void excluirRemoveLancamentoManual() {
        Lancamento manual = new Lancamento(
                TipoLancamento.DESPESA,
                CategoriaLancamento.LIMPEZA,
                "Lavagem completa",
                new BigDecimal("90.00"),
                LocalDate.of(2026, 11, 20));
        when(repository.findById(1L)).thenReturn(Optional.of(manual));

        service.excluir(1L);

        verify(repository).delete(manual);
    }

    @Test
    void excluirBloqueiaLancamentoAutomaticoDeLocacao() {
        Cliente cliente = new Cliente("Maria da Silva", "52998224725", "maria@exemplo.com", "34999990000");
        Veiculo veiculo = new Veiculo("BRA2E19", "Renault Kwid 1.0 Zen", CategoriaVeiculo.ECONOMICO,
                new BigDecimal("120.00"), SituacaoVeiculo.DISPONIVEL);
        Locacao locacao = new Locacao(cliente, veiculo,
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 14),
                new BigDecimal("120.00"), new BigDecimal("480.00"), StatusLocacao.FINALIZADA);
        Lancamento automatico = new Lancamento(
                TipoLancamento.RECEITA,
                CategoriaLancamento.LOCACAO,
                "Locação #1",
                new BigDecimal("480.00"),
                LocalDate.of(2026, 11, 14),
                locacao);
        when(repository.findById(2L)).thenReturn(Optional.of(automatico));

        assertThatThrownBy(() -> service.excluir(2L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("automaticamente");

        verify(repository, never()).delete(any());
    }

    @Test
    void excluirLancaNaoEncontradoQuandoIdNaoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.excluir(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
