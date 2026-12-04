package ma.fstt.profils.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    /** A clock the test can move forward. */
    private static final class HorlogeMobile extends Clock {
        private Instant maintenant = Instant.parse("2026-12-02T10:00:00Z");

        void avancer(Duration duree) {
            maintenant = maintenant.plus(duree);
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
            return maintenant;
        }
    }

    private HorlogeMobile horloge;
    private LoginAttemptService service;

    @BeforeEach
    void preparer() {
        horloge = new HorlogeMobile();
        service = new LoginAttemptService(5, Duration.ofMinutes(15), horloge);
    }

    private void echouer(String cle, int fois) {
        for (int i = 0; i < fois; i++) {
            service.echec(cle);
        }
    }

    @Test
    void quatreEchecsNeBloquentPas() {
        echouer("sara", 4);
        assertThat(service.estBloque("sara")).isFalse();
    }

    @Test
    void leCinquiemeEchecBloque() {
        echouer("sara", 5);
        assertThat(service.estBloque("sara")).isTrue();
    }

    @Test
    void leBlocageSeLeveApresLaDuree() {
        echouer("sara", 5);
        horloge.avancer(Duration.ofMinutes(14));
        assertThat(service.estBloque("sara")).isTrue();
        horloge.avancer(Duration.ofMinutes(2));
        assertThat(service.estBloque("sara")).isFalse();
    }

    @Test
    void apresLeveeDuBlocageLeCompteurRepartDeZero() {
        echouer("sara", 5);
        horloge.avancer(Duration.ofMinutes(16));
        echouer("sara", 4);
        assertThat(service.estBloque("sara")).isFalse();
    }

    @Test
    void uneReussiteRemetLeCompteurAZero() {
        echouer("sara", 4);
        service.reussite("sara");
        echouer("sara", 4);
        assertThat(service.estBloque("sara")).isFalse();
    }

    @Test
    void lesComptesSontIndependants() {
        echouer("sara", 5);
        assertThat(service.estBloque("sara")).isTrue();
        assertThat(service.estBloque("admin")).isFalse();
    }

    @Test
    void unNomInconnuEstTraiteCommeUnNomConnu() {
        echouer("personne-n-existe", 5);
        assertThat(service.estBloque("personne-n-existe")).isTrue();
    }
}
