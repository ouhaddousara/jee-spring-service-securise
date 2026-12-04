package ma.fstt.profils.service.exception;

/** The requested resource does not exist (HTTP 404 / GraphQL NOT_FOUND). */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
