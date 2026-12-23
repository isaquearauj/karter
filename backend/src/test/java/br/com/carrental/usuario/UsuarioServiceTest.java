package br.com.carrental.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.carrental.shared.exception.CampoInvalidoException;
import br.com.carrental.shared.exception.ConflitoException;
import br.com.carrental.shared.exception.RecursoNaoEncontradoException;
import br.com.carrental.usuario.dto.RedefinirSenhaRequest;
import br.com.carrental.usuario.dto.UsuarioAtualizacaoRequest;
import br.com.carrental.usuario.dto.UsuarioRequest;
import br.com.carrental.usuario.dto.UsuarioResponse;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final Pageable PAGINA = PageRequest.of(0, 20);

    @Mock
    private UsuarioRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UsuarioService service;

    @BeforeEach
    void preparar() {
        service = new UsuarioService(repository, passwordEncoder);
    }

    private static Usuario usuarioComId(Long id, String nome, String email, PerfilUsuario perfil) {
        Usuario usuario = new Usuario(nome, email, "{bcrypt}hash-atual", perfil);
        try {
            Field campoId = Usuario.class.getDeclaredField("id");
            campoId.setAccessible(true);
            campoId.set(usuario, id);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
        return usuario;
    }

    @Test
    void criarSalvaUsuarioComEmailNormalizadoESenhaCodificada() {
        var request = new UsuarioRequest("  Carlos Souza ", " Carlos@Karter.Dev ", PerfilUsuario.FUNCIONARIO, "senha1234");
        when(repository.existsByEmail("carlos@karter.dev")).thenReturn(false);
        when(passwordEncoder.encode("senha1234")).thenReturn("{bcrypt}hash-gerado");
        when(repository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        UsuarioResponse resposta = service.criar(request);

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(salvo.capture());
        assertThat(salvo.getValue().getNome()).isEqualTo("Carlos Souza");
        assertThat(salvo.getValue().getEmail()).isEqualTo("carlos@karter.dev");
        assertThat(salvo.getValue().getSenhaHash()).isEqualTo("{bcrypt}hash-gerado");
        assertThat(salvo.getValue().isAtivo()).isTrue();
        assertThat(resposta.email()).isEqualTo("carlos@karter.dev");
        assertThat(resposta.perfil()).isEqualTo(PerfilUsuario.FUNCIONARIO);
    }

    @Test
    void criarBloqueiaEmailDuplicado() {
        var request = new UsuarioRequest("Carlos", "carlos@karter.dev", PerfilUsuario.FUNCIONARIO, "senha1234");
        when(repository.existsByEmail("carlos@karter.dev")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(request))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um usuário cadastrado com este e-mail.");
        verify(repository, never()).save(any());
    }

    @Test
    void cadastrarFuncionarioSalvaSempreComoFuncionarioAtivoComEmailNormalizado() {
        when(repository.existsByEmail("marina@karter.dev")).thenReturn(false);
        when(passwordEncoder.encode("senhaSegura123")).thenReturn("{bcrypt}hash-gerado");
        when(repository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Usuario resultado = service.cadastrarFuncionario("  Marina Silva ", " Marina@Karter.Dev ", "senhaSegura123");

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(salvo.capture());
        assertThat(salvo.getValue().getNome()).isEqualTo("Marina Silva");
        assertThat(salvo.getValue().getEmail()).isEqualTo("marina@karter.dev");
        assertThat(salvo.getValue().getSenhaHash()).isEqualTo("{bcrypt}hash-gerado");
        assertThat(salvo.getValue().getPerfil()).isEqualTo(PerfilUsuario.FUNCIONARIO);
        assertThat(salvo.getValue().isAtivo()).isTrue();
        assertThat(resultado).isSameAs(salvo.getValue());
    }

    @Test
    void cadastrarFuncionarioBloqueiaEmailDuplicado() {
        when(repository.existsByEmail("marina@karter.dev")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrarFuncionario("Marina", " MARINA@karter.dev ", "senhaSegura123"))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um usuário cadastrado com este e-mail.");
        verify(repository, never()).save(any());
    }

    @Test
    void buscarPorIdRetornaUsuario() {
        when(repository.findById(1L))
                .thenReturn(Optional.of(usuarioComId(1L, "Ana Admin", "admin@karter.dev", PerfilUsuario.ADMIN)));

        assertThat(service.buscarPorId(1L).nome()).isEqualTo("Ana Admin");
    }

    @Test
    void buscarPorIdInexistenteLancaNaoEncontrado() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void listarSemBuscaRetornaTodos() {
        when(repository.findAll(PAGINA))
                .thenReturn(new PageImpl<>(List.of(usuarioComId(1L, "Ana", "ana@karter.dev", PerfilUsuario.ADMIN))));

        Page<UsuarioResponse> pagina = service.listar("  ", PAGINA);

        assertThat(pagina.getContent()).hasSize(1);
    }

    @Test
    void listarComBuscaFiltraPorNomeOuEmail() {
        when(repository.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase("ana", "ana", PAGINA))
                .thenReturn(Page.empty());

        service.listar(" ana ", PAGINA);

        verify(repository).findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase("ana", "ana", PAGINA);
    }

    @Test
    void atualizarIncrementaVersaoSessaoQuandoPerfilOuAtivoMudam() {
        Usuario funcionario = usuarioComId(2L, "Fábio", "fabio@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(2L)).thenReturn(Optional.of(funcionario));
        when(repository.existsByEmailAndIdNot("fabio@karter.dev", 2L)).thenReturn(false);
        when(repository.saveAndFlush(funcionario)).thenReturn(funcionario);

        service.atualizar(2L,
                new UsuarioAtualizacaoRequest("Fábio", "fabio@karter.dev", PerfilUsuario.ADMIN, true), 1L);
        assertThat(funcionario.getVersaoSessao()).isEqualTo(1L);

        when(repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN)).thenReturn(2L);
        service.atualizar(2L,
                new UsuarioAtualizacaoRequest("Fábio", "fabio@karter.dev", PerfilUsuario.ADMIN, false), 1L);
        assertThat(funcionario.getVersaoSessao()).isEqualTo(2L);
    }

    @Test
    void atualizarNaoIncrementaVersaoSessaoQuandoApenasNomeOuEmailMudam() {
        Usuario funcionario = usuarioComId(2L, "Fábio", "fabio@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(2L)).thenReturn(Optional.of(funcionario));
        when(repository.existsByEmailAndIdNot("novo@karter.dev", 2L)).thenReturn(false);
        when(repository.saveAndFlush(funcionario)).thenReturn(funcionario);

        service.atualizar(2L,
                new UsuarioAtualizacaoRequest("Fábio Silva", "NOVO@karter.dev", PerfilUsuario.FUNCIONARIO, true), 1L);

        assertThat(funcionario.getVersaoSessao()).isZero();
        assertThat(funcionario.getEmail()).isEqualTo("novo@karter.dev");
    }

    @Test
    void atualizarBloqueiaAutoDesativacaoEAutoRebaixamento() {
        Usuario admin = usuarioComId(1L, "Ana Admin", "admin@karter.dev", PerfilUsuario.ADMIN);
        when(repository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.atualizar(1L,
                new UsuarioAtualizacaoRequest("Ana Admin", "admin@karter.dev", PerfilUsuario.ADMIN, false), 1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Você não pode desativar ou rebaixar o seu próprio usuário.");

        assertThatThrownBy(() -> service.atualizar(1L,
                new UsuarioAtualizacaoRequest("Ana Admin", "admin@karter.dev", PerfilUsuario.FUNCIONARIO, true), 1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Você não pode desativar ou rebaixar o seu próprio usuário.");

        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void atualizarBloqueiaDesativarOuRebaixarUltimoAdminAtivo() {
        Usuario admin = usuarioComId(2L, "Outro Admin", "outro@karter.dev", PerfilUsuario.ADMIN);
        when(repository.findById(2L)).thenReturn(Optional.of(admin));
        when(repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.atualizar(2L,
                new UsuarioAtualizacaoRequest("Outro Admin", "outro@karter.dev", PerfilUsuario.ADMIN, false), 99L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O sistema precisa de pelo menos um administrador ativo.");

        assertThatThrownBy(() -> service.atualizar(2L,
                new UsuarioAtualizacaoRequest("Outro Admin", "outro@karter.dev", PerfilUsuario.FUNCIONARIO, true), 99L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O sistema precisa de pelo menos um administrador ativo.");

        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void atualizarBloqueiaEmailDeOutroUsuario() {
        Usuario usuario = usuarioComId(2L, "Fábio", "fabio@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(2L)).thenReturn(Optional.of(usuario));
        when(repository.existsByEmailAndIdNot("admin@karter.dev", 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizar(2L,
                new UsuarioAtualizacaoRequest("Fábio", "admin@karter.dev", PerfilUsuario.FUNCIONARIO, true), 1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um usuário cadastrado com este e-mail.");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void redefinirSenhaCodificaNovaSenhaEIncrementaVersaoSessao() {
        Usuario usuario = usuarioComId(2L, "Fábio", "fabio@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(2L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode("novaSenha123")).thenReturn("{bcrypt}novo-hash");
        when(repository.saveAndFlush(usuario)).thenReturn(usuario);

        service.redefinirSenha(2L, new RedefinirSenhaRequest("novaSenha123"));

        assertThat(usuario.getSenhaHash()).isEqualTo("{bcrypt}novo-hash");
        assertThat(usuario.getVersaoSessao()).isEqualTo(1L);
    }

    @Test
    void alterarPropriaSenhaValidaSenhaAtualEIncrementaVersao() {
        Usuario usuario = usuarioComId(2L, "Fábio", "fabio@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(2L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("atual123", "{bcrypt}hash-atual")).thenReturn(true);
        when(passwordEncoder.encode("nova1234")).thenReturn("{bcrypt}novo-hash");
        when(repository.saveAndFlush(usuario)).thenReturn(usuario);

        Usuario atualizado = service.alterarPropriaSenha(2L, "atual123", "nova1234");

        assertThat(atualizado.getSenhaHash()).isEqualTo("{bcrypt}novo-hash");
        assertThat(atualizado.getVersaoSessao()).isEqualTo(1L);
    }

    @Test
    void alterarPropriaSenhaRejeitaSenhaAtualIncorreta() {
        Usuario usuario = usuarioComId(2L, "Fábio", "fabio@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(2L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("errada", "{bcrypt}hash-atual")).thenReturn(false);

        assertThatThrownBy(() -> service.alterarPropriaSenha(2L, "errada", "nova1234"))
                .isInstanceOf(CampoInvalidoException.class)
                .satisfies(ex -> {
                    CampoInvalidoException campo = (CampoInvalidoException) ex;
                    assertThat(campo.getCampo()).isEqualTo("senhaAtual");
                    assertThat(campo.getMensagemCampo()).isEqualTo("Senha atual incorreta.");
                });
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void sessaoValidaRetornaVerdadeiroApenasParaUsuarioAtivoComMesmaVersao() {
        Usuario ativo = usuarioComId(1L, "Ana", "ana@karter.dev", PerfilUsuario.ADMIN);
        when(repository.findById(1L)).thenReturn(Optional.of(ativo));

        assertThat(service.sessaoValida(1L, 0L)).isTrue();
        assertThat(service.sessaoValida(1L, 1L)).isFalse();

        ativo.atualizar("Ana", "ana@karter.dev", PerfilUsuario.ADMIN, false);
        assertThat(service.sessaoValida(1L, ativo.getVersaoSessao())).isFalse();

        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThat(service.sessaoValida(99L, 0L)).isFalse();
    }

    @Test
    void modoDemoBloqueiaAlteracoesNasContasPadraoELiberaOutrosUsuarios() {
        UsuarioService servicoDemo = new UsuarioService(repository, passwordEncoder, true);
        Usuario adminDemo = usuarioComId(1L, "Ana Admin", "admin@karter.dev", PerfilUsuario.ADMIN);
        Usuario comum = usuarioComId(3L, "Carlos", "carlos@karter.dev", PerfilUsuario.FUNCIONARIO);
        when(repository.findById(1L)).thenReturn(Optional.of(adminDemo));
        when(repository.findById(3L)).thenReturn(Optional.of(comum));
        when(passwordEncoder.matches("atual123", "{bcrypt}hash-atual")).thenReturn(true);
        when(passwordEncoder.encode("nova1234")).thenReturn("{bcrypt}novo-hash");
        when(repository.saveAndFlush(comum)).thenReturn(comum);

        assertThatThrownBy(() -> servicoDemo.alterarPropriaSenha(1L, "atual123", "nova1234"))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("As contas padrão do ambiente de demonstração não podem ser alteradas.");
        assertThatThrownBy(() -> servicoDemo.redefinirSenha(1L, new RedefinirSenhaRequest("nova1234")))
                .isInstanceOf(ConflitoException.class);
        assertThatThrownBy(() -> servicoDemo.atualizar(
                1L, new UsuarioAtualizacaoRequest("Ana", "admin@karter.dev", PerfilUsuario.ADMIN, true), 2L))
                .isInstanceOf(ConflitoException.class);

        Usuario atualizado = servicoDemo.alterarPropriaSenha(3L, "atual123", "nova1234");
        assertThat(atualizado.getSenhaHash()).isEqualTo("{bcrypt}novo-hash");
    }
}
