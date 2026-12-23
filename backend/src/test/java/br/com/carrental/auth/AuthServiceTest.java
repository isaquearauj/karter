package br.com.carrental.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.carrental.auth.dto.AlterarSenhaRequest;
import br.com.carrental.auth.dto.CadastroRequest;
import br.com.carrental.auth.dto.LoginRequest;
import br.com.carrental.shared.exception.MuitasTentativasException;
import br.com.carrental.shared.exception.NaoAutenticadoException;
import br.com.carrental.usuario.PerfilUsuario;
import br.com.carrental.usuario.Usuario;
import br.com.carrental.usuario.UsuarioService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ControleTentativasLogin controleTentativas;

    @InjectMocks
    private AuthService service;

    private static Usuario usuarioAtivo() {
        Usuario usuario = new Usuario("Ana Admin", "admin@karter.dev", "{bcrypt}hash-valido", PerfilUsuario.ADMIN);
        try {
            Field campoId = Usuario.class.getDeclaredField("id");
            campoId.setAccessible(true);
            campoId.set(usuario, 1L);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
        return usuario;
    }

    @Test
    void autenticarComCredenciaisValidasZeraFalhasERetornaUsuario() {
        Usuario usuario = usuarioAtivo();
        when(controleTentativas.estaBloqueado("admin@karter.dev")).thenReturn(false);
        when(usuarioService.buscarPorEmailNormalizado("admin@karter.dev")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("karter123", "{bcrypt}hash-valido")).thenReturn(true);

        var resultado = service.autenticar(new LoginRequest(" Admin@Karter.Dev ", "karter123"));

        verify(controleTentativas).registrarSucesso("admin@karter.dev");
        assertThat(resultado.principal().id()).isEqualTo(1L);
        assertThat(resultado.principal().perfil()).isEqualTo("ADMIN");
        assertThat(resultado.usuario().email()).isEqualTo("admin@karter.dev");
    }

    @Test
    void autenticarComEmailInexistenteExecutaHashParaTempoConstanteERegistraFalha() {
        when(controleTentativas.estaBloqueado("naoexiste@karter.dev")).thenReturn(false);
        when(usuarioService.buscarPorEmailNormalizado("naoexiste@karter.dev")).thenReturn(Optional.empty());
        when(passwordEncoder.matches(eq("qualquer"), anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.autenticar(new LoginRequest("naoexiste@karter.dev", "qualquer")))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessage("E-mail ou senha inválidos.");

        verify(passwordEncoder).matches(eq("qualquer"), anyString());
        verify(controleTentativas).registrarFalha("naoexiste@karter.dev");
    }

    @Test
    void autenticarComSenhaIncorretaLancaNaoAutenticadoERegistraFalha() {
        Usuario usuario = usuarioAtivo();
        when(controleTentativas.estaBloqueado("admin@karter.dev")).thenReturn(false);
        when(usuarioService.buscarPorEmailNormalizado("admin@karter.dev")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("errada", "{bcrypt}hash-valido")).thenReturn(false);

        assertThatThrownBy(() -> service.autenticar(new LoginRequest("admin@karter.dev", "errada")))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessage("E-mail ou senha inválidos.");

        verify(controleTentativas).registrarFalha("admin@karter.dev");
    }

    @Test
    void autenticarComUsuarioInativoRetornaMesmaMensagemDeErro() {
        Usuario usuario = usuarioAtivo();
        usuario.atualizar("Ana Admin", "admin@karter.dev", PerfilUsuario.ADMIN, false);
        when(controleTentativas.estaBloqueado("admin@karter.dev")).thenReturn(false);
        when(usuarioService.buscarPorEmailNormalizado("admin@karter.dev")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("karter123", "{bcrypt}hash-valido")).thenReturn(true);

        assertThatThrownBy(() -> service.autenticar(new LoginRequest("admin@karter.dev", "karter123")))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessage("E-mail ou senha inválidos.");

        verify(controleTentativas).registrarFalha("admin@karter.dev");
    }

    @Test
    void autenticarQuandoBloqueadoLancaMuitasTentativasSemConsultarBanco() {
        when(controleTentativas.estaBloqueado("admin@karter.dev")).thenReturn(true);

        assertThatThrownBy(() -> service.autenticar(new LoginRequest("admin@karter.dev", "karter123")))
                .isInstanceOf(MuitasTentativasException.class)
                .hasMessage("Muitas tentativas de login. Tente novamente em alguns minutos.");

        verifyNoInteractions(usuarioService, passwordEncoder);
    }

    @Test
    void obterUsuarioLogadoLancaNaoAutenticadoSeInativo() {
        Usuario usuario = usuarioAtivo();
        usuario.atualizar("Ana Admin", "admin@karter.dev", PerfilUsuario.ADMIN, false);
        when(usuarioService.buscarOpcionalPorId(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.obterUsuarioLogado(1L))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessage("Faça login para continuar.");
    }

    @Test
    void alterarPropriaSenhaRetornaPrincipalComNovaVersaoSessao() {
        Usuario atualizado = usuarioAtivo();
        atualizado.alterarSenha("{bcrypt}novo-hash");
        when(usuarioService.alterarPropriaSenha(1L, "karter123", "novaSenha123")).thenReturn(atualizado);

        var principal = service.alterarPropriaSenha(1L, new AlterarSenhaRequest("karter123", "novaSenha123"));

        assertThat(principal.versaoSessao()).isEqualTo(1L);
    }

    @Test
    void cadastrarDelegaParaUsuarioServiceERetornaPrincipalFuncionario() {
        Usuario cadastrado = new Usuario(
                "Marina Silva", "marina@karter.dev", "{bcrypt}hash-novo", PerfilUsuario.FUNCIONARIO);
        try {
            Field campoId = Usuario.class.getDeclaredField("id");
            campoId.setAccessible(true);
            campoId.set(cadastrado, 10L);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }

        when(usuarioService.cadastrarFuncionario("Marina Silva", "marina@karter.dev", "senhaSegura123"))
                .thenReturn(cadastrado);

        var resultado = service.cadastrar(new CadastroRequest("Marina Silva", " marina@karter.dev ", "senhaSegura123"));

        verify(usuarioService).cadastrarFuncionario("Marina Silva", "marina@karter.dev", "senhaSegura123");
        assertThat(resultado.principal().id()).isEqualTo(10L);
        assertThat(resultado.principal().email()).isEqualTo("marina@karter.dev");
        assertThat(resultado.principal().perfil()).isEqualTo("FUNCIONARIO");
        assertThat(resultado.principal().versaoSessao()).isZero();
        assertThat(resultado.usuario().id()).isEqualTo(10L);
        assertThat(resultado.usuario().nome()).isEqualTo("Marina Silva");
        assertThat(resultado.usuario().email()).isEqualTo("marina@karter.dev");
        assertThat(resultado.usuario().perfil()).isEqualTo(PerfilUsuario.FUNCIONARIO);
    }
}
