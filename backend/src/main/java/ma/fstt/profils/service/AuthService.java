package ma.fstt.profils.service;

import ma.fstt.profils.service.dto.LoginRequest;
import ma.fstt.profils.service.dto.LoginResponse;
import ma.fstt.profils.service.dto.MoiDto;
import org.springframework.security.access.prepost.PreAuthorize;

/** Authentication use cases. {@link #login} is the only public method of the whole service layer. */
public interface AuthService {

    /** Public by nature: nobody is authenticated yet. Protected by the login throttling instead. */
    LoginResponse login(LoginRequest demande);

    @PreAuthorize("isAuthenticated()")
    MoiDto moi();
}
