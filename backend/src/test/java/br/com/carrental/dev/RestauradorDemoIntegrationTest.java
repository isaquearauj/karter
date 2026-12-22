package br.com.carrental.dev;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import br.com.carrental.TestcontainersConfiguration;
import br.com.carrental.auth.ControleTentativasLogin;
import br.com.carrental.cliente.Cliente;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.financeiro.LancamentoRepository;
import br.com.carrental.locacao.LocacaoRepository;
import br.com.carrental.locacao.StatusLocacao;
import br.com.carrental.shared.exception.ConflitoException;
import br.com.carrental.usuario.PerfilUsuario;
import br.com.carrental.usuario.Usuario;
import br.com.carrental.usuario.UsuarioRepository;
import br.com.carrental.usuario.UsuarioService;
import br.com.carrental.usuario.dto.RedefinirSenhaRequest;
import br.com.carrental.usuario.dto.UsuarioAtualizacaoRequest;
import br.com.carrental.usuario.dto.UsuarioRequest;
import br.com.carrental.veiculo.SituacaoVeiculo;
import br.com.carrental.veiculo.VeiculoRepository;

@SpringBootTest(properties = "app.demo.reset-cron=-")
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class RestauradorDemoIntegrationTest {

    @Autowired
    private RestauradorDemo restauradorDemo;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private LocacaoRepository locacaoRepository;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private ControleTentativasLogin controleTentativasLogin;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioService usuarioService;

    @Test
    void restaurarRecompoeEstadoInicialAposAlteracoesEDelecoes() {
        long totalLocacoesInicial = locacaoRepository.count();
        long totalLancamentosInicial = lancamentoRepository.count();

        assertThat(usuarioRepository.count()).isEqualTo(2);
        assertThat(clienteRepository.count()).isEqualTo(12);
        assertThat(veiculoRepository.count()).isEqualTo(12);
        assertThat(totalLocacoesInicial).isEqualTo(12);
        assertThat(totalLancamentosInicial).isGreaterThan(0);

        // Simula alterações feitas durante o uso público do ambiente de demonstração.
        lancamentoRepository.deleteAllInBatch();
        locacaoRepository.deleteAllInBatch();
        veiculoRepository.deleteAllInBatch();
        clienteRepository.deleteAllInBatch();
        clienteRepository.save(new Cliente("Visitante Temporário", "52998224725", "visitante@exemplo.com", "34999990000"));

        Usuario admin = usuarioRepository.findByEmail("admin@karter.dev").orElseThrow();
        admin.atualizar(admin.getNome(), admin.getEmail(), admin.getPerfil(), false);
        usuarioRepository.save(admin);

        for (int i = 0; i < 5; i++) {
            controleTentativasLogin.registrarFalha("visitante@exemplo.com");
        }
        assertThat(controleTentativasLogin.estaBloqueado("visitante@exemplo.com")).isTrue();
        // Contas padrão da demo não ficam travadas para outros visitantes.
        for (int i = 0; i < 5; i++) {
            controleTentativasLogin.registrarFalha("admin@karter.dev");
        }
        assertThat(controleTentativasLogin.estaBloqueado("admin@karter.dev")).isFalse();

        restauradorDemo.restaurar();

        List<Usuario> usuarios = usuarioRepository.findAll();
        assertThat(usuarios).hasSize(2);
        assertThat(usuarios).allSatisfy(u -> {
            assertThat(u.isAtivo()).isTrue();
            assertThat(passwordEncoder.matches("karter123", u.getSenhaHash())).isTrue();
        });
        assertThat(usuarioRepository.findByEmail("admin@karter.dev"))
                .isPresent()
                .get()
                .extracting(Usuario::getPerfil)
                .isEqualTo(PerfilUsuario.ADMIN);
        assertThat(usuarioRepository.findByEmail("funcionario@karter.dev"))
                .isPresent()
                .get()
                .extracting(Usuario::getPerfil)
                .isEqualTo(PerfilUsuario.FUNCIONARIO);

        assertThat(clienteRepository.count()).isEqualTo(12);
        assertThat(clienteRepository.existsByCpf("52998224725")).isFalse();

        assertThat(veiculoRepository.count()).isEqualTo(12);
        Map<SituacaoVeiculo, Long> veiculosPorSituacao = veiculoRepository.contarPorSituacao(null).stream()
                .collect(Collectors.toMap(
                        VeiculoRepository.ContagemPorSituacao::getSituacao,
                        VeiculoRepository.ContagemPorSituacao::getQuantidade));
        assertThat(veiculosPorSituacao)
                .containsEntry(SituacaoVeiculo.DISPONIVEL, 7L)
                .containsEntry(SituacaoVeiculo.ALUGADO, 3L)
                .containsEntry(SituacaoVeiculo.EM_MANUTENCAO, 2L);

        assertThat(locacaoRepository.count()).isEqualTo(totalLocacoesInicial);
        assertThat(locacaoRepository.countByStatus(StatusLocacao.ABERTA)).isEqualTo(3);
        assertThat(locacaoRepository.countByStatus(StatusLocacao.FINALIZADA)).isEqualTo(7);
        assertThat(locacaoRepository.countByStatus(StatusLocacao.CANCELADA)).isEqualTo(2);

        assertThat(lancamentoRepository.count()).isEqualTo(totalLancamentosInicial);
        assertThat(controleTentativasLogin.estaBloqueado("visitante@exemplo.com")).isFalse();
    }

    @Test
    void perfilDemoProtegeContasPadraoELiberaAlteracaoParaNovosUsuarios() {
        Usuario admin = usuarioRepository.findByEmail("admin@karter.dev").orElseThrow();
        Usuario funcionario = usuarioRepository.findByEmail("funcionario@karter.dev").orElseThrow();

        assertThatThrownBy(() -> usuarioService.alterarPropriaSenha(admin.getId(), "karter123", "novaSenha123"))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("As contas padrão do ambiente de demonstração não podem ser alteradas.");

        assertThatThrownBy(() -> usuarioService.redefinirSenha(
                funcionario.getId(), new RedefinirSenhaRequest("novaSenha123")))
                .isInstanceOf(ConflitoException.class);

        assertThatThrownBy(() -> usuarioService.atualizar(
                funcionario.getId(),
                new UsuarioAtualizacaoRequest("Outro Nome", funcionario.getEmail(), PerfilUsuario.FUNCIONARIO, false),
                admin.getId()))
                .isInstanceOf(ConflitoException.class);

        // Um usuário novo criado durante a demonstração pode alterar a própria senha normalmente.
        var criado = usuarioService.criar(
                new UsuarioRequest("Visitante Teste", "visitante@karter.dev", PerfilUsuario.FUNCIONARIO, "senhaInicial1"));
        usuarioService.alterarPropriaSenha(criado.id(), "senhaInicial1", "senhaAlterada2");

        Usuario atualizado = usuarioRepository.findById(criado.id()).orElseThrow();
        assertThat(passwordEncoder.matches("senhaAlterada2", atualizado.getSenhaHash())).isTrue();

        restauradorDemo.restaurar();
    }
}
