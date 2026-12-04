package ma.fstt.profils.service.exception;

/** The request is malformed, e.g. a missing body (HTTP 400). */
public class RequeteInvalideException extends RuntimeException {

    public RequeteInvalideException(String message) {
        super(message);
    }
}
