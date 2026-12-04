package ma.fstt.profils.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ma.fstt.profils.service.AuthService;
import ma.fstt.profils.service.dto.LoginRequest;
import ma.fstt.profils.service.dto.LoginResponse;
import ma.fstt.profils.service.dto.MoiDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** POST /api/auth/login and GET /api/auth/me. */
@Component
@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    private final AuthService auth;

    @Autowired
    public AuthResource(AuthService auth) {
        this.auth = auth;
    }

    @POST
    @Path("/login")
    public LoginResponse login(LoginRequest demande) {
        return auth.login(demande);
    }

    @GET
    @Path("/me")
    public MoiDto moi() {
        return auth.moi();
    }
}
