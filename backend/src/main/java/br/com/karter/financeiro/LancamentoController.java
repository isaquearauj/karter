package br.com.karter.financeiro;

import java.net.URI;
import java.time.LocalDate;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.karter.financeiro.dto.LancamentoRequest;
import br.com.karter.financeiro.dto.LancamentoResponse;
import br.com.karter.financeiro.dto.ResumoFinanceiroResponse;
import br.com.karter.shared.web.PaginaResponse;
import br.com.karter.shared.web.Paginacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/lancamentos")
@Tag(name = "Financeiro")
public class LancamentoController {

    private final LancamentoService service;

    public LancamentoController(LancamentoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Registra um lançamento manual de receita ou despesa")
    public ResponseEntity<LancamentoResponse> registrar(@Valid @RequestBody LancamentoRequest request) {
        LancamentoResponse lancamento = service.registrar(request);
        return ResponseEntity.created(URI.create("/api/v1/lancamentos/" + lancamento.id())).body(lancamento);
    }

    @GetMapping
    @Operation(summary = "Lista lançamentos financeiros com paginação e filtros por tipo e período")
    public PaginaResponse<LancamentoResponse> listar(
            @RequestParam(required = false) TipoLancamento tipo,
            @RequestParam(required = false) LocalDate dataInicio,
            @RequestParam(required = false) LocalDate dataFim,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "" + Paginacao.TAMANHO_PADRAO) int tamanho) {
        return PaginaResponse.de(
                service.listar(
                        tipo,
                        dataInicio,
                        dataFim,
                        Paginacao.de(pagina, tamanho, Sort.by(Sort.Direction.DESC, "data", "id"))));
    }

    @GetMapping("/resumo")
    @Operation(summary = "Retorna os totais de receitas, despesas e saldo do período filtrado")
    public ResumoFinanceiroResponse resumo(
            @RequestParam(required = false) TipoLancamento tipo,
            @RequestParam(required = false) LocalDate dataInicio,
            @RequestParam(required = false) LocalDate dataFim) {
        return service.resumo(tipo, dataInicio, dataFim);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um lançamento manual pelo id")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
