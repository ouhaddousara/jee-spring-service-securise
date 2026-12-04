package ma.fstt.profils.api;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.List;
import ma.fstt.profils.service.exception.ConflitException;
import ma.fstt.profils.service.exception.IdentifiantsInvalidesException;
import ma.fstt.profils.service.exception.OperationInterditeException;
import ma.fstt.profils.service.exception.RequeteInvalideException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import ma.fstt.profils.service.exception.TropDeTentativesException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

/**
 * Single place where exceptions become HTTP answers. Jersey catches exceptions raised inside
 * resources before Spring Security can see them, so security exceptions are translated here too.
 * Anything unexpected becomes a generic 500: details go to the log, never to the client.
 */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionMapper.class);

    @Override
    public Response toResponse(Throwable ex) {
        if (ex instanceof AccessDeniedException) {
            return reponse(403, "Accès refusé");
        }
        if (ex instanceof AuthenticationException || ex instanceof IdentifiantsInvalidesException) {
            return reponse(401, ex instanceof IdentifiantsInvalidesException ? ex.getMessage() : "Authentification requise");
        }
        if (ex instanceof TropDeTentativesException) {
            return reponse(429, ex.getMessage());
        }
        if (ex instanceof RessourceIntrouvableException) {
            return reponse(404, ex.getMessage());
        }
        if (ex instanceof ConflitException || ex instanceof OperationInterditeException) {
            return reponse(409, ex.getMessage());
        }
        if (ex instanceof RequeteInvalideException) {
            return reponse(400, ex.getMessage());
        }
        if (ex instanceof ConstraintViolationException cve) {
            List<String> details = cve.getConstraintViolations().stream()
                    .map(ApiExceptionMapper::decrire)
                    .sorted()
                    .toList();
            return corps(new ErreurDto(400, "Requête invalide", details), 400);
        }
        if (ex instanceof WebApplicationException web) {
            int status = web.getResponse().getStatus();
            return reponse(status, messagePourStatut(status));
        }
        LOG.error("Erreur non prévue dans l'API", ex);
        return reponse(500, "Erreur interne");
    }

    private static String decrire(ConstraintViolation<?> v) {
        String chemin = v.getPropertyPath().toString();
        return chemin + " " + v.getMessage();
    }

    private static String messagePourStatut(int status) {
        return switch (status) {
            case 400 -> "Requête invalide";
            case 401 -> "Authentification requise";
            case 403 -> "Accès refusé";
            case 404 -> "Ressource introuvable";
            case 405 -> "Méthode non autorisée";
            case 415 -> "Type de contenu non supporté";
            default -> status >= 500 ? "Erreur interne" : "Requête refusée";
        };
    }

    private static Response reponse(int status, String message) {
        return corps(ErreurDto.de(status, message), status);
    }

    private static Response corps(ErreurDto erreur, int status) {
        return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE).entity(erreur).build();
    }
}
