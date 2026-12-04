package ma.fstt.profils.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * In-memory throttling of failed logins, keyed by the normalized account name (whether or not the
 * account exists, so the throttling itself reveals nothing). State is lost at restart and is not
 * shared between instances: an assumed limit for a single-node workshop application.
 */
@Component
public class LoginAttemptService {

    private static final int TAILLE_MAX_AVANT_NETTOYAGE = 10_000;

    private static final class Etat {
        int echecs;
        Instant dernierEchec;
        Instant bloqueJusqua;
    }

    private final int maxEchecs;
    private final Duration dureeBlocage;
    private final Clock horloge;
    private final Map<String, Etat> etats = new HashMap<>();

    @Autowired
    public LoginAttemptService(@Value("${app.login.max-attempts:5}") int maxEchecs,
                               @Value("${app.login.lock-minutes:15}") long minutesBlocage,
                               Clock horloge) {
        this(maxEchecs, Duration.ofMinutes(minutesBlocage), horloge);
    }

    public LoginAttemptService(int maxEchecs, Duration dureeBlocage, Clock horloge) {
        this.maxEchecs = maxEchecs;
        this.dureeBlocage = dureeBlocage;
        this.horloge = horloge;
    }

    public synchronized boolean estBloque(String cle) {
        Etat etat = etats.get(cle);
        if (etat == null || etat.bloqueJusqua == null) {
            return false;
        }
        if (horloge.instant().isBefore(etat.bloqueJusqua)) {
            return true;
        }
        etats.remove(cle); // lock expired: start again from zero
        return false;
    }

    public synchronized void echec(String cle) {
        nettoyerSiNecessaire();
        Instant maintenant = horloge.instant();
        Etat etat = etats.computeIfAbsent(cle, k -> new Etat());
        if (etat.bloqueJusqua != null && !maintenant.isBefore(etat.bloqueJusqua)) {
            etat.echecs = 0;
            etat.bloqueJusqua = null;
        }
        etat.echecs++;
        etat.dernierEchec = maintenant;
        if (etat.echecs >= maxEchecs) {
            etat.bloqueJusqua = maintenant.plus(dureeBlocage);
        }
    }

    public synchronized void reussite(String cle) {
        etats.remove(cle);
    }

    private void nettoyerSiNecessaire() {
        if (etats.size() < TAILLE_MAX_AVANT_NETTOYAGE) {
            return;
        }
        Instant limite = horloge.instant().minus(dureeBlocage);
        etats.values().removeIf(e -> e.dernierEchec != null && e.dernierEchec.isBefore(limite));
    }
}
