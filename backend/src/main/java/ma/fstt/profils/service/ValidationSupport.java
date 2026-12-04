package ma.fstt.profils.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import ma.fstt.profils.service.exception.RequeteInvalideException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Runs Bean Validation explicitly in the service layer. One mechanism for both entry points
 * (Jersey and GraphQL), so a rule cannot be forgotten on one of them.
 */
@Component
public class ValidationSupport {

    private final Validator validator;

    @Autowired
    public ValidationSupport(Validator validator) {
        this.validator = validator;
    }

    public void valider(Object objet) {
        if (objet == null) {
            throw new RequeteInvalideException("Corps de requête manquant");
        }
        Set<ConstraintViolation<Object>> violations = validator.validate(objet);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
