package br.com.carrental.financeiro;

import static br.com.carrental.TestSecurity.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import br.com.carrental.TestcontainersConfiguration;
import br.com.carrental.cliente.Cliente;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.locacao.Locacao;
import br.com.carrental.locacao.LocacaoRepository;
import br.com.carrental.locacao.StatusLocacao;
import br.com.carrental.veiculo.CategoriaVeiculo;
import br.com.carrental.veiculo.SituacaoVeiculo;
import br.com.carrental.veiculo.Veiculo;
import br.com.carrental.veiculo.VeiculoRepository;

/** Teste de integração do módulo financeiro em PostgreSQL real (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
class LancamentoControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private LocacaoRepository locacaoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @BeforeEach
    @AfterEach
    void limparTabelas() {
        lancamentoRepository.deleteAll();
        locacaoRepository.deleteAll();
        veiculoRepository.deleteAll();
        clienteRepository.deleteAll();
    }

    @Test
    void registraLancamentoManualEListaComPaginacao() throws Exception {
        String body = """
                {
                  "tipo": "DESPESA",
                  "categoria": "MANUTENCAO",
                  "descricao": "Troca de óleo — Onix",
                  "valor": 280.50,
                  "data": "2026-11-25"
                }
                """;

        mvc.perform(post("/api/v1/lancamentos").with(csrfCookie()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.categoria").value("MANUTENCAO"))
                .andExpect(jsonPath("$.descricao").value("Troca de óleo — Onix"))
                .andExpect(jsonPath("$.valor").value(280.50))
                .andExpect(jsonPath("$.data").value("2026-11-25"))
                .andExpect(jsonPath("$.automatico").value(false));

        mvc.perform(get("/api/v1/lancamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].descricao").value("Troca de óleo — Onix"));
    }

    @Test
    void filtraLancamentosEResumoPorPeriodoETipo() throws Exception {
        lancamentoRepository.save(new Lancamento(
                TipoLancamento.RECEITA, CategoriaLancamento.MULTA, "Multa atraso",
                new BigDecimal("200.00"), LocalDate.of(2026, 10, 15)));
        lancamentoRepository.save(new Lancamento(
                TipoLancamento.RECEITA, CategoriaLancamento.LOCACAO, "Locação avulsa",
                new BigDecimal("1000.00"), LocalDate.of(2026, 11, 10)));
        lancamentoRepository.save(new Lancamento(
                TipoLancamento.DESPESA, CategoriaLancamento.SEGURO, "Seguro frota",
                new BigDecimal("400.00"), LocalDate.of(2026, 11, 12)));

        mvc.perform(get("/api/v1/lancamentos")
                        .param("dataInicio", "2026-11-01")
                        .param("dataFim", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.itens", hasSize(2)));

        mvc.perform(get("/api/v1/lancamentos")
                        .param("tipo", "RECEITA")
                        .param("dataInicio", "2026-11-01")
                        .param("dataFim", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].categoria").value("LOCACAO"));

        mvc.perform(get("/api/v1/lancamentos/resumo")
                        .param("dataInicio", "2026-11-01")
                        .param("dataFim", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(1000.00))
                .andExpect(jsonPath("$.totalDespesas").value(400.00))
                .andExpect(jsonPath("$.saldo").value(600.00));
    }

    @Test
    void rejeitaLancamentoComCategoriaIncompativelOuCamposInvalidos() throws Exception {
        mvc.perform(post("/api/v1/lancamentos").with(csrfCookie()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros", hasSize(5)));

        String incompativel = """
                {
                  "tipo": "RECEITA",
                  "categoria": "SEGURO",
                  "descricao": "Incompatível",
                  "valor": 150.00,
                  "data": "2026-11-25"
                }
                """;
        mvc.perform(post("/api/v1/lancamentos").with(csrfCookie()).contentType(MediaType.APPLICATION_JSON).content(incompativel))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A categoria selecionada não corresponde ao tipo do lançamento."));
    }

    @Test
    void rejeitaPeriodoInvalidoNaListagemENoResumo() throws Exception {
        mvc.perform(get("/api/v1/lancamentos")
                        .param("dataInicio", "2026-11-20")
                        .param("dataFim", "2026-11-10"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/lancamentos/resumo")
                        .param("dataInicio", "2026-11-20")
                        .param("dataFim", "2026-11-10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void excluiLancamentoManualEBloqueiaExclusaoDeLancamentoAutomatico() throws Exception {
        Lancamento manual = lancamentoRepository.save(new Lancamento(
                TipoLancamento.DESPESA, CategoriaLancamento.LIMPEZA, "Lavagem",
                new BigDecimal("80.00"), LocalDate.of(2026, 11, 20)));

        mvc.perform(delete("/api/v1/lancamentos/{id}", manual.getId()).with(csrfCookie()))
                .andExpect(status().isNoContent());
        assertThat(lancamentoRepository.existsById(manual.getId())).isFalse();

        Cliente cliente = clienteRepository.save(
                new Cliente("Maria da Silva", "52998224725", "maria@exemplo.com", "34999990000"));
        Veiculo veiculo = veiculoRepository.save(
                new Veiculo("BRA2E19", "Renault Kwid 1.0 Zen", CategoriaVeiculo.ECONOMICO,
                        new BigDecimal("120.00"), SituacaoVeiculo.DISPONIVEL));
        Locacao locacao = locacaoRepository.save(new Locacao(
                cliente, veiculo, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12),
                LocalDate.of(2026, 11, 12), new BigDecimal("120.00"), new BigDecimal("240.00"),
                StatusLocacao.FINALIZADA));
        Lancamento automatico = lancamentoRepository.save(new Lancamento(
                TipoLancamento.RECEITA, CategoriaLancamento.LOCACAO, "Locação #" + locacao.getId(),
                new BigDecimal("240.00"), LocalDate.of(2026, 11, 12), locacao));

        mvc.perform(delete("/api/v1/lancamentos/{id}", automatico.getId()).with(csrfCookie()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Lançamentos gerados automaticamente por locação não podem ser excluídos."));
        assertThat(lancamentoRepository.existsById(automatico.getId())).isTrue();

        mvc.perform(delete("/api/v1/lancamentos/{id}", 99999L).with(csrfCookie()))
                .andExpect(status().isNotFound());
    }
}
