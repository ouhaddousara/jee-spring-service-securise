package ma.fstt.profils.graphql;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import ma.fstt.profils.service.exception.ConflitException;
import ma.fstt.profils.service.exception.OperationInterditeException;
import ma.fstt.profils.service.exception.RequeteInvalideException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

/**
 * Maps exceptions raised by data fetchers to GraphQL errors with a stable classification and a
 * client-safe message. Unexpected exceptions are logged and reported as a generic INTERNAL_ERROR.
 */
@Component
public class GraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter {

    private static final Logger LOG = LoggerFactory.getLogger(GraphQlExceptionResolver.class);

    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        if (ex instanceof AccessDeniedException) {
            return erreur(env, ErrorType.FORBIDDEN, "Accès refusé");
        }
        if (ex instanceof AuthenticationException) {
            return erreur(env, ErrorType.UNAUTHORIZED, "Authentification requise");
        }
        if (ex instanceof RessourceIntrouvableException) {
            return erreur(env, ErrorType.NOT_FOUND, ex.getMessage());
        }
        if (ex instanceof ConflitException || ex instanceof OperationInterditeException
                || ex instanceof RequeteInvalideException) {
            return erreur(env, ErrorType.BAD_REQUEST, ex.getMessage());
        }
        if (ex instanceof ConstraintViolationException cve) {
            String message = cve.getConstraintViolations().stream()
                    .map(GraphQlExceptionResolver::decrire)
                    .sorted()
                    .reduce((a, b) -> a + " ; " + b)
                    .orElse("Requête invalide");
            return erreur(env, ErrorType.BAD_REQUEST, message);
        }
        LOG.error("Erreur non prévue dans GraphQL", ex);
        return erreur(env, ErrorType.INTERNAL_ERROR, "Erreur interne");
    }

    private static String decrire(ConstraintViolation<?> v) {
        return v.getPropertyPath() + " " + v.getMessage();
    }

    private static GraphQLError erreur(DataFetchingEnvironment env, ErrorType type, String message) {
        return GraphqlErrorBuilder.newError(env).errorType(type).message(message).build();
    }
}
