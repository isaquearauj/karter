package br.com.carrental.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.com.carrental.usuario.UsuarioService;

/**
 * Proteção em memória contra força bruta no login: após 5 falhas consecutivas dentro da janela de
 * 15 minutos para o mesmo e-mail normalizado, bloqueia novas tentativas por 15 minutos. Um login
 * bem-sucedido zera o contador. Usa cache LRU com teto fixo em O(1) para impedir crescimento
 * ilimitado de memória sob ataques de spray de e-mails.
 */
@Component
public class ControleTentativasLogin {

    static final int MAX_FALHAS = 5;
    static final Duration DURACAO_BLOQUEIO = Duration.ofMinutes(15);
    static final int LIMITE_ENTRADAS_PADRAO = 10_000;
    private static final Set<String> CONTAS_DEMO_ISENTAS = Set.of("admin@karter.dev", "funcionario@karter.dev");

    private record EstadoTentativas(int falhas, Instant bloqueadoAte, Instant ultimaTentativa) {
    }

    private final Clock clock;
    private final boolean isentarContasDemo;
    private final LinkedHashMap<String, EstadoTentativas> registros;

    public ControleTentativasLogin(Clock clock) {
        this(clock, LIMITE_ENTRADAS_PADRAO, false);
    }

    ControleTentativasLogin(Clock clock, int limiteEntradas) {
        this(clock, limiteEntradas, false);
    }

    @Autowired
    public ControleTentativasLogin(
            Clock clock,
            @Value("${app.demo.proteger-contas-padrao:false}") boolean isentarContasDemo) {
        this(clock, LIMITE_ENTRADAS_PADRAO, isentarContasDemo);
    }

    ControleTentativasLogin(Clock clock, int limiteEntradas, boolean isentarContasDemo) {
        this.clock = clock;
        this.isentarContasDemo = isentarContasDemo;
        this.registros = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, EstadoTentativas> eldest) {
                return size() > limiteEntradas;
            }
        };
    }

    public synchronized boolean estaBloqueado(String email) {
        String chave = UsuarioService.normalizarEmail(email);
        if (isentarContasDemo && CONTAS_DEMO_ISENTAS.contains(chave)) {
            return false;
        }
        EstadoTentativas estado = registros.get(chave);
        if (estado == null || estado.bloqueadoAte() == null) {
            return false;
        }
        Instant agora = clock.instant();
        if (agora.isBefore(estado.bloqueadoAte())) {
            return true;
        }
        registros.remove(chave);
        return false;
    }

    public synchronized void registrarFalha(String email) {
        String chave = UsuarioService.normalizarEmail(email);
        if (isentarContasDemo && CONTAS_DEMO_ISENTAS.contains(chave)) {
            return;
        }
        Instant agora = clock.instant();
        EstadoTentativas atual = registros.get(chave);

        if (atual == null
                || (atual.bloqueadoAte() != null && !agora.isBefore(atual.bloqueadoAte()))
                || (atual.bloqueadoAte() == null && atual.ultimaTentativa().isBefore(agora.minus(DURACAO_BLOQUEIO)))) {
            registros.put(chave, new EstadoTentativas(1, null, agora));
            return;
        }

        int novasFalhas = atual.falhas() + 1;
        Instant bloqueadoAte = novasFalhas >= MAX_FALHAS ? agora.plus(DURACAO_BLOQUEIO) : atual.bloqueadoAte();
        registros.put(chave, new EstadoTentativas(novasFalhas, bloqueadoAte, agora));
    }

    public synchronized void registrarSucesso(String email) {
        registros.remove(UsuarioService.normalizarEmail(email));
    }

    public synchronized void limpar() {
        registros.clear();
    }

    synchronized int tamanhoAtual() {
        return registros.size();
    }
}
