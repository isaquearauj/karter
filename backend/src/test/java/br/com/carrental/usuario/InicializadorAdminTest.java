package br.com.carrental.usuario;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

@ExtendWith(MockitoExtension.class)
class InicializadorAdminTest {

    @Mock
    private UsuarioService usuarioService;

    @Test
    void criaAdminQuandoTabelaVaziaEVariaveisDefinidas() {
        when(usuarioService.existeAlgumUsuario()).thenReturn(false);
        var inicializador = new InicializadorAdmin(
                usuarioService, "  Admin Geral ", "admin@karter.dev", "senhaForte123");

        inicializador.run(new DefaultApplicationArguments());

        verify(usuarioService).criarAdminInicial("Admin Geral", "admin@karter.dev", "senhaForte123");
    }

    @Test
    void naoCriaQuandoJaExistemUsuarios() {
        when(usuarioService.existeAlgumUsuario()).thenReturn(true);
        var inicializador = new InicializadorAdmin(
                usuarioService, "Admin", "admin@karter.dev", "senhaForte123");

        inicializador.run(new DefaultApplicationArguments());

        verify(usuarioService, never()).criarAdminInicial(anyString(), anyString(), anyString());
    }

    @Test
    void naoCriaQuandoVariaveisAusentes() {
        when(usuarioService.existeAlgumUsuario()).thenReturn(false);
        var inicializador = new InicializadorAdmin(usuarioService, "Administrador", "", "");

        inicializador.run(new DefaultApplicationArguments());

        verify(usuarioService, never()).criarAdminInicial(anyString(), anyString(), anyString());
    }

    @Test
    void naoCriaQuandoSenhaForaDoLimite() {
        when(usuarioService.existeAlgumUsuario()).thenReturn(false);
        var inicializador = new InicializadorAdmin(usuarioService, "Administrador", "admin@karter.dev", "curta");

        inicializador.run(new DefaultApplicationArguments());

        verify(usuarioService, never()).criarAdminInicial(anyString(), anyString(), anyString());
    }
}
