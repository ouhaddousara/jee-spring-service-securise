package ma.fstt.profils.service.exception;

/** Too many failed logins for this account name (HTTP 429). */
public class TropDeTentativesException extends RuntimeException {

    public TropDeTentativesException() {
        super("Trop de tentatives de connexion. Réessayez plus tard.");
    }
}
