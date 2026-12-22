package br.com.carrental.usuario;

import java.net.URI;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.carrental.shared.security.UsuarioAutenticado;
import br.com.carrental.shared.web.PaginaResponse;
import br.com.carrental.shared.web.Paginacao;
import br.com.carrental.usuario.dto.RedefinirSenhaRequest;
import br.com.carrental.usuario.dto.UsuarioAtualizacaoRequest;
import br.com.carrental.usuario.dto.UsuarioRequest;
import br.com.carrental.usuario.dto.UsuarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuários")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cadastra um usuário")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioRequest request) {
        UsuarioResponse usuario = service.criar(request);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + usuario.id())).body(usuario);
    }

    @GetMapping
    @Operation(summary = "Lista usuários com paginação e busca por nome ou e-mail")
    public PaginaResponse<UsuarioResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "" + Paginacao.TAMANHO_PADRAO) int tamanho) {
        return PaginaResponse.de(service.listar(busca, Paginacao.de(pagina, tamanho, Sort.by("nome"))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um usuário pelo id")
    public UsuarioResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de um usuário")
    public UsuarioResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioAtualizacaoRequest request,
            Authentication authentication) {
        Long usuarioAutenticadoId = authentication != null
                && authentication.getPrincipal() instanceof UsuarioAutenticado principal
                        ? principal.id()
                        : null;
        return service.atualizar(id, request, usuarioAutenticadoId);
    }

    @PatchMapping("/{id}/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Redefine a senha de um usuário")
    public void redefinirSenha(@PathVariable Long id, @Valid @RequestBody RedefinirSenhaRequest request) {
        service.redefinirSenha(id, request);
    }
}
