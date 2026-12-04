package ma.fstt.profils.service.exception;

/** The request conflicts with existing data, e.g. a duplicate username (HTTP 409). */
public class ConflitException extends RuntimeException {

    public ConflitException(String message) {
        super(message);
    }
}
