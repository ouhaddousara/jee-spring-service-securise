package ma.fstt.profils.service.exception;

/** A business rule forbids the operation, e.g. deleting your own account (HTTP 409). */
public class OperationInterditeException extends RuntimeException {

    public OperationInterditeException(String message) {
        super(message);
    }
}
