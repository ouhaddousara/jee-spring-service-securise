package ma.fstt.profils.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import ma.fstt.profils.service.DroitService;
import ma.fstt.profils.service.dto.DroitDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** GET /api/droits : the catalogue of rights. */
@Component
@Path("/droits")
@Produces(MediaType.APPLICATION_JSON)
public class DroitResource {

    private final DroitService droits;

    @Autowired
    public DroitResource(DroitService droits) {
        this.droits = droits;
    }

    @GET
    public List<DroitDto> lister() {
        return droits.lister();
    }
}
