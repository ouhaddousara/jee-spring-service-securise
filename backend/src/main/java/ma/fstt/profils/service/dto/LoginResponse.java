package ma.fstt.profils.service.dto;

import java.util.List;

/** Answer of a successful login: the access token and what the front end needs to display. */
public record LoginResponse(
        String token,
        String type,
        long expiresInSeconds,
        String username,
        List<String> authorities) {
}
