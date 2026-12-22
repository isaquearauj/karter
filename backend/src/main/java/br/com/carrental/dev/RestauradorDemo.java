package br.com.carrental.dev;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.carrental.auth.ControleTentativasLogin;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.financeiro.LancamentoRepository;
import br.com.carrental.locacao.LocacaoRepository;
import br.com.carrental.usuario.Usuario;
import br.com.carrental.usuario.UsuarioRepository;
import br.com.carrental.veiculo.VeiculoRepository;
import jakarta.persistence.EntityManager;

/**
 * Restaura diariamente o banco de dados do ambiente de demonstração para o estado inicial
 * definido em {@link DadosFicticios}. Além do agendamento às 03:00 BRT, verifica na inicialização
 * se os dados são de um dia anterior (cobrindo instâncias que hibernam de madrugada, como o Render Free).
 * Ativo exclusivamente no perfil {@code demo}.
 */
@Component
@Profile("demo")
@EnableScheduling
@Order(5)
public class RestauradorDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RestauradorDemo.class);
    private static final ZoneId FUSO_DEMO = ZoneId.of("America/Sao_Paulo");

    private final LancamentoRepository lancamentoRepository;
    private final LocacaoRepository locacaoRepository;
    private final VeiculoRepository veiculoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ControleTentativasLogin controleTentativasLogin;
    private final DadosFicticios dadosFicticios;
    private final EntityManager entityManager;
    private final Clock clock;

    public RestauradorDemo(
            LancamentoRepository lancamentoRepository,
            LocacaoRepository locacaoRepository,
            VeiculoRepository veiculoRepository,
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            ControleTentativasLogin controleTentativasLogin,
            DadosFicticios dadosFicticios,
            EntityManager entityManager,
            Clock clock) {
        this.lancamentoRepository = lancamentoRepository;
        this.locacaoRepository = locacaoRepository;
        this.veiculoRepository = veiculoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.controleTentativasLogin = controleTentativasLogin;
        this.dadosFicticios = dadosFicticios;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDate hoje = LocalDate.now(clock.withZone(FUSO_DEMO));
        LocalDate dataBase = usuarioRepository.findByEmail("admin@karter.dev")
                .map(Usuario::getCriadoEm)
                .map(instante -> instante.atZone(FUSO_DEMO).toLocalDate())
                .orElse(null);

        if (dataBase == null || dataBase.isBefore(hoje)) {
            restaurar();
        }
    }

    @Scheduled(cron = "${app.demo.reset-cron:0 0 3 * * *}", zone = "America/Sao_Paulo")
    @Transactional
    public void restaurar() {
        log.info("Iniciando restauração do ambiente de demonstração.");
        lancamentoRepository.deleteAllInBatch();
        locacaoRepository.deleteAllInBatch();
        veiculoRepository.deleteAllInBatch();
        clienteRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        entityManager.clear();
        dadosFicticios.popularSeVazio();
        controleTentativasLogin.limpar();
        log.info("Restauração do ambiente de demonstração concluída.");
    }
}
