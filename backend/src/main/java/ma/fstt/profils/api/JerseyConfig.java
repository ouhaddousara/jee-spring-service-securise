package ma.fstt.profils.api;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jersey application mounted under /api. Resources are Spring beans registered as instances, so
 * Spring owns their lifecycle and injection and Jersey only dispatches requests to them.
 */
@Component
@ApplicationPath("/api")
public class JerseyConfig extends ResourceConfig {

    @Autowired
    public JerseyConfig(AuthResource auth, ProfilResource profils, DroitResource droits, JsonMapper mapper) {
        register(auth);
        register(profils);
        register(droits);
        register(new JsonMessageBodyProvider(mapper));
        register(new ApiExceptionMapper());
        // Let Spring Security report 401/403 itself instead of Jersey committing the response first.
        property("jersey.config.server.response.setStatusOverSendError", true);
        // Only the providers registered above: no second JSON provider picked up by classpath scanning.
        property("jersey.config.disableAutoDiscovery", true);
    }
}
