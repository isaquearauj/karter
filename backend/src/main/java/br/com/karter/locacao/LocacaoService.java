package br.com.karter.locacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.karter.cliente.Cliente;
import br.com.karter.cliente.ClienteService;
import br.com.karter.financeiro.LancamentoService;
import br.com.karter.locacao.dto.DevolucaoRequest;
import br.com.karter.locacao.dto.LocacaoRequest;
import br.com.karter.locacao.dto.LocacaoResponse;
import br.com.karter.shared.exception.ConflitoException;
import br.com.karter.shared.exception.DadosInvalidosException;
import br.com.karter.shared.exception.RecursoNaoEncontradoException;
import br.com.karter.shared.util.Texto;
import br.com.karter.veiculo.SituacaoVeiculo;
import br.com.karter.veiculo.Veiculo;
import br.com.karter.veiculo.VeiculoService;

@Service
@Transactional(readOnly = true)
public class LocacaoService {

    private final LocacaoRepository repository;
    private final ClienteService clienteService;
    private final VeiculoService veiculoService;
    private final LancamentoService lancamentoService;

    public LocacaoService(
            LocacaoRepository repository,
            ClienteService clienteService,
            VeiculoService veiculoService,
            LancamentoService lancamentoService) {
        this.repository = repository;
        this.clienteService = clienteService;
        this.veiculoService = veiculoService;
        this.lancamentoService = lancamentoService;
    }

    @Transactional
    public LocacaoResponse registrar(LocacaoRequest request) {
        validarDatas(request.dataRetirada(), request.dataPrevistaDevolucao());

        Cliente cliente = clienteService.obter(request.clienteId());
        Veiculo veiculo = veiculoService.obter(request.veiculoId());

        if (veiculo.getSituacao() != SituacaoVeiculo.DISPONIVEL) {
            throw new ConflitoException("Veículo não está disponível para locação.");
        }

        long diarias = Math.max(1L, ChronoUnit.DAYS.between(request.dataRetirada(), request.dataPrevistaDevolucao()));
        BigDecimal valorDiaria = veiculo.getValorDiaria();
        BigDecimal valorPrevisto = valorDiaria.multiply(BigDecimal.valueOf(diarias));

        veiculo.alterarSituacao(SituacaoVeiculo.ALUGADO);

        Locacao locacao = new Locacao(
                cliente,
                veiculo,
                request.dataRetirada(),
                request.dataPrevistaDevolucao(),
                valorDiaria,
                valorPrevisto,
                StatusLocacao.ABERTA);

        return LocacaoResponse.de(repository.save(locacao));
    }

    public LocacaoResponse buscarPorId(Long id) {
        Locacao locacao = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Locação não encontrada."));
        return LocacaoResponse.de(locacao);
    }

    public Page<LocacaoResponse> listar(FiltroStatusLocacao status, String busca, Pageable pageable) {
        StatusLocacao statusEntidade = switch (status) {
            case ABERTA, ATRASADA -> StatusLocacao.ABERTA;
            case FINALIZADA -> StatusLocacao.FINALIZADA;
            case CANCELADA -> StatusLocacao.CANCELADA;
            case null -> null;
        };
        boolean somenteNoPrazo = status == FiltroStatusLocacao.ABERTA;
        boolean somenteAtrasadas = status == FiltroStatusLocacao.ATRASADA;
        String termo = busca == null ? "" : busca.trim();
        String buscaCpf = Texto.apenasDigitos(termo);
        String buscaPlaca = normalizarPlaca(termo);

        return repository
                .filtrar(
                        statusEntidade,
                        somenteNoPrazo,
                        somenteAtrasadas,
                        LocalDate.now(),
                        termo,
                        buscaCpf,
                        buscaPlaca,
                        pageable)
                .map(LocacaoResponse::de);
    }

    private static String normalizarPlaca(String valor) {
        return valor == null ? "" : valor.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    @Transactional
    public LocacaoResponse devolver(Long id, DevolucaoRequest request) {
        Locacao locacao = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Locação não encontrada."));

        if (locacao.getStatus() != StatusLocacao.ABERTA) {
            throw new ConflitoException("Esta locação não está aberta.");
        }
        if (request.situacaoVeiculo() == SituacaoVeiculo.ALUGADO) {
            throw new DadosInvalidosException("Após a devolução o veículo deve ficar disponível ou em manutenção.");
        }
        if (request.dataDevolucao().isBefore(locacao.getDataRetirada())) {
            throw new DadosInvalidosException("A data de devolução não pode ser anterior à data de retirada.");
        }

        long diarias = Math.max(1L, ChronoUnit.DAYS.between(locacao.getDataRetirada(), request.dataDevolucao()));
        BigDecimal valorFinal = locacao.getValorDiaria().multiply(BigDecimal.valueOf(diarias));

        locacao.devolver(request.dataDevolucao(), valorFinal);
        locacao.getVeiculo().alterarSituacao(request.situacaoVeiculo());
        lancamentoService.registrarReceitaDeLocacao(locacao);

        return LocacaoResponse.de(locacao);
    }

    public ResumoLocacoes consultarResumoIndicadores(LocalDate dataInicio, LocalDate dataFim) {
        LocalDate hoje = LocalDate.now();
        long abertas = repository.countByStatus(StatusLocacao.ABERTA);
        long atrasadas = repository.countByStatusAndDataPrevistaDevolucaoBefore(StatusLocacao.ABERTA, hoje);
        long finalizadasNoPeriodo = repository.contarPorStatusEDataDevolucao(
                StatusLocacao.FINALIZADA, dataInicio, dataFim);
        long registradasNoPeriodo = repository.contarPorDataRetirada(dataInicio, dataFim);
        return new ResumoLocacoes(abertas, atrasadas, finalizadasNoPeriodo, registradasNoPeriodo);
    }

    public record ResumoLocacoes(
            long abertas,
            long atrasadas,
            long finalizadasNoPeriodo,
            long registradasNoPeriodo) {
    }

    private static void validarDatas(LocalDate dataRetirada, LocalDate dataPrevistaDevolucao) {
        if (dataRetirada.isBefore(LocalDate.now())) {
            throw new DadosInvalidosException("A data de retirada não pode ser anterior à data atual.");
        }
        if (dataPrevistaDevolucao.isBefore(dataRetirada)) {
            throw new DadosInvalidosException("A data prevista de devolução não pode ser anterior à data de retirada.");
        }
    }
}
