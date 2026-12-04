package ma.fstt.profils.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import ma.fstt.profils.service.ProfilService;
import ma.fstt.profils.service.dto.ProfilDto;
import ma.fstt.profils.service.dto.ProfilSaisie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** CRUD of profiles under /api/profils. */
@Component
@Path("/profils")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProfilResource {

    private final ProfilService profils;

    @Autowired
    public ProfilResource(ProfilService profils) {
        this.profils = profils;
    }

    @GET
    public List<ProfilDto> lister() {
        return profils.lister();
    }

    @GET
    @Path("/{id}")
    public ProfilDto trouver(@PathParam("id") Long id) {
        return profils.trouver(id);
    }

    @POST
    public Response creer(ProfilSaisie saisie) {
        ProfilDto cree = profils.creer(saisie);
        return Response.created(URI.create("/api/profils/" + cree.id())).entity(cree).build();
    }

    @PUT
    @Path("/{id}")
    public ProfilDto modifier(@PathParam("id") Long id, ProfilSaisie saisie) {
        return profils.modifier(id, saisie);
    }

    @DELETE
    @Path("/{id}")
    public Response supprimer(@PathParam("id") Long id) {
        profils.supprimer(id);
        return Response.noContent().build();
    }
}
