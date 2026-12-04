package ma.fstt.profils.service.exception;

/**
 * Login failed. The message is deliberately the same whatever the cause (unknown user, wrong
 * password, disabled account) so that the API cannot be used to enumerate accounts.
 */
public class IdentifiantsInvalidesException extends RuntimeException {

    public IdentifiantsInvalidesException() {
        super("Identifiants invalides");
    }
}
