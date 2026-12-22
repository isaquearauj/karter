package br.com.carrental.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class ControleTentativasLoginTest {

    private static final class RelogioAjustavel extends Clock {

        private Instant atual;

        RelogioAjustavel(Instant inicial) {
            this.atual = inicial;
        }

        void avancar(Duration duracao) {
            atual = atual.plus(duracao);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return atual;
        }
    }

    @Test
    void bloqueiaAposCincoFalhasNormalizandoEmailEDesbloqueiaAposQuinzeMinutos() {
        var relogio = new RelogioAjustavel(Instant.parse("2026-11-25T10:00:00Z"));
        var controle = new ControleTentativasLogin(relogio);

        for (int i = 0; i < 4; i++) {
            controle.registrarFalha("admin@karter.dev");
            assertThat(controle.estaBloqueado("ADMIN@karter.dev")).isFalse();
        }

        controle.registrarFalha("  Admin@Karter.Dev ");
        assertThat(controle.estaBloqueado("admin@karter.dev")).isTrue();
        assertThat(controle.estaBloqueado("outro@karter.dev")).isFalse();

        relogio.avancar(Duration.ofMinutes(14).plusSeconds(59));
        assertThat(controle.estaBloqueado("admin@karter.dev")).isTrue();

        relogio.avancar(Duration.ofSeconds(1));
        assertThat(controle.estaBloqueado("admin@karter.dev")).isFalse();
    }

    @Test
    void sucessoZeraContadorDeFalhas() {
        var relogio = new RelogioAjustavel(Instant.parse("2026-11-25T10:00:00Z"));
        var controle = new ControleTentativasLogin(relogio);

        for (int i = 0; i < 4; i++) {
            controle.registrarFalha("admin@karter.dev");
        }
        controle.registrarSucesso(" ADMIN@karter.dev ");
        controle.registrarFalha("admin@karter.dev");

        assertThat(controle.estaBloqueado("admin@karter.dev")).isFalse();
    }

    @Test
    void falhasAntigasAbaixoDoLimiteExpiramAposJanelaDeInatividade() {
        var relogio = new RelogioAjustavel(Instant.parse("2026-11-25T10:00:00Z"));
        var controle = new ControleTentativasLogin(relogio);

        for (int i = 0; i < 4; i++) {
            controle.registrarFalha("admin@karter.dev");
        }
        relogio.avancar(Duration.ofMinutes(16));
        controle.registrarFalha("admin@karter.dev");

        assertThat(controle.estaBloqueado("admin@karter.dev")).isFalse();
    }

    @Test
    void respeitaTetoRigidoDeEntradasSobSprayDeEmails() {
        var relogio = new RelogioAjustavel(Instant.parse("2026-11-25T10:00:00Z"));
        var controle = new ControleTentativasLogin(relogio, 50);

        for (int i = 0; i < 200; i++) {
            controle.registrarFalha("ataque" + i + "@exemplo.com");
        }

        assertThat(controle.tamanhoAtual()).isLessThanOrEqualTo(50);
    }
}
