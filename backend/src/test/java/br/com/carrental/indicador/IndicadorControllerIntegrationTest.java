package br.com.carrental.indicador;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import br.com.carrental.TestcontainersConfiguration;
import br.com.carrental.cliente.Cliente;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.financeiro.CategoriaLancamento;
import br.com.carrental.financeiro.Lancamento;
import br.com.carrental.financeiro.LancamentoRepository;
import br.com.carrental.financeiro.TipoLancamento;
import br.com.carrental.locacao.Locacao;
import br.com.carrental.locacao.LocacaoRepository;
import br.com.carrental.locacao.StatusLocacao;
import br.com.carrental.veiculo.CategoriaVeiculo;
import br.com.carrental.veiculo.SituacaoVeiculo;
import br.com.carrental.veiculo.Veiculo;
import br.com.carrental.veiculo.VeiculoRepository;

/** Teste de integração do painel de indicadores em PostgreSQL real (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
class IndicadorControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private LocacaoRepository locacaoRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @BeforeEach
    @AfterEach
    void limparTabelas() {
        lancamentoRepository.deleteAll();
        locacaoRepository.deleteAll();
        veiculoRepository.deleteAll();
        clienteRepository.deleteAll();
    }

    @Test
    void retornaIndicadoresDeFrotaLocacoesFinanceiroESerieDeSeisMeses() throws Exception {
        Cliente cliente = clienteRepository.save(
                new Cliente("Maria da Silva", "52998224725", "maria@exemplo.com", "34999990000"));
        Veiculo disponivel = veiculoRepository.save(
                new Veiculo("BRA2E19", "Renault Kwid", CategoriaVeiculo.ECONOMICO,
                        new BigDecimal("120.00"), SituacaoVeiculo.DISPONIVEL));
        Veiculo alugado = veiculoRepository.save(
                new Veiculo("QWE4R56", "Fiat Mobi", CategoriaVeiculo.ECONOMICO,
                        new BigDecimal("115.00"), SituacaoVeiculo.ALUGADO));
        veiculoRepository.save(
                new Veiculo("ASD4F56", "VW Polo", CategoriaVeiculo.HATCH,
                        new BigDecimal("150.00"), SituacaoVeiculo.EM_MANUTENCAO));

        LocalDate hoje = LocalDate.now();
        // 1 locação aberta atrasada
        locacaoRepository.save(new Locacao(
                cliente, alugado, hoje.minusDays(5), hoje.minusDays(1), null,
                new BigDecimal("115.00"), new BigDecimal("460.00"), StatusLocacao.ABERTA));
        // 1 locação finalizada no mês
        locacaoRepository.save(new Locacao(
                cliente, disponivel, LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 8),
                LocalDate.of(2026, 11, 8), new BigDecimal("120.00"), new BigDecimal("360.00"),
                StatusLocacao.FINALIZADA));

        // Lançamentos em novembro e outubro de 2026
        lancamentoRepository.save(new Lancamento(
                TipoLancamento.RECEITA, CategoriaLancamento.LOCACAO, "Locação novembro",
                new BigDecimal("1500.00"), LocalDate.of(2026, 11, 10)));
        lancamentoRepository.save(new Lancamento(
                TipoLancamento.DESPESA, CategoriaLancamento.MANUTENCAO, "Manutenção novembro",
                new BigDecimal("500.00"), LocalDate.of(2026, 11, 15)));
        lancamentoRepository.save(new Lancamento(
                TipoLancamento.RECEITA, CategoriaLancamento.LOCACAO, "Locação outubro",
                new BigDecimal("900.00"), LocalDate.of(2026, 10, 12)));

        mvc.perform(get("/api/v1/indicadores")
                        .param("dataInicio", "2026-11-01")
                        .param("dataFim", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.frota.total").value(3))
                .andExpect(jsonPath("$.frota.disponiveis").value(1))
                .andExpect(jsonPath("$.frota.alugados").value(1))
                .andExpect(jsonPath("$.frota.emManutencao").value(1))
                .andExpect(jsonPath("$.frota.taxaOcupacao").value(33.3))
                .andExpect(jsonPath("$.locacoes.abertas").value(1))
                .andExpect(jsonPath("$.locacoes.atrasadas").value(1))
                .andExpect(jsonPath("$.locacoes.finalizadasNoPeriodo").value(1))
                .andExpect(jsonPath("$.financeiro.receitas").value(1500.00))
                .andExpect(jsonPath("$.financeiro.despesas").value(500.00))
                .andExpect(jsonPath("$.financeiro.saldo").value(1000.00))
                .andExpect(jsonPath("$.receitasDespesasMensais", hasSize(6)))
                .andExpect(jsonPath("$.receitasDespesasMensais[0].mes").value("2026-06"))
                .andExpect(jsonPath("$.receitasDespesasMensais[4].mes").value("2026-10"))
                .andExpect(jsonPath("$.receitasDespesasMensais[4].receitas").value(900.00))
                .andExpect(jsonPath("$.receitasDespesasMensais[5].mes").value("2026-11"))
                .andExpect(jsonPath("$.receitasDespesasMensais[5].receitas").value(1500.00))
                .andExpect(jsonPath("$.receitasDespesasMensais[5].despesas").value(500.00));

        // Sem filtro de período: considera todos os lançamentos (outubro + novembro)
        mvc.perform(get("/api/v1/indicadores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.financeiro.receitas").value(2400.00))
                .andExpect(jsonPath("$.financeiro.despesas").value(500.00))
                .andExpect(jsonPath("$.financeiro.saldo").value(1900.00));
    }

    @Test
    void rejeitaPeriodoInvalido() throws Exception {
        mvc.perform(get("/api/v1/indicadores")
                        .param("dataInicio", "2026-11-25")
                        .param("dataFim", "2026-11-10"))
                .andExpect(status().isBadRequest());
    }
}
