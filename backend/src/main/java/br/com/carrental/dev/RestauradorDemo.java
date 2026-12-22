package br.com.carrental.dev;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.carrental.auth.ControleTentativasLogin;
import br.com.carrental.cliente.ClienteRepository;
import br.com.carrental.financeiro.LancamentoRepository;
import br.com.carrental.locacao.LocacaoRepository;
import br.com.carrental.usuario.UsuarioRepository;
import br.com.carrental.veiculo.VeiculoRepository;
import jakarta.persistence.EntityManager;

/**
 * Restaura diariamente o banco de dados do ambiente de demonstração para o estado inicial
 * definido em {@link DadosFicticios}. Ativo exclusivamente no perfil {@code demo}.
 */
@Component
@Profile("demo")
@EnableScheduling
public class RestauradorDemo {

    private static final Logger log = LoggerFactory.getLogger(RestauradorDemo.class);

    private final LancamentoRepository lancamentoRepository;
    private final LocacaoRepository locacaoRepository;
    private final VeiculoRepository veiculoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ControleTentativasLogin controleTentativasLogin;
    private final DadosFicticios dadosFicticios;
    private final EntityManager entityManager;

    public RestauradorDemo(
            LancamentoRepository lancamentoRepository,
            LocacaoRepository locacaoRepository,
            VeiculoRepository veiculoRepository,
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            ControleTentativasLogin controleTentativasLogin,
            DadosFicticios dadosFicticios,
            EntityManager entityManager) {
        this.lancamentoRepository = lancamentoRepository;
        this.locacaoRepository = locacaoRepository;
        this.veiculoRepository = veiculoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.controleTentativasLogin = controleTentativasLogin;
        this.dadosFicticios = dadosFicticios;
        this.entityManager = entityManager;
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
