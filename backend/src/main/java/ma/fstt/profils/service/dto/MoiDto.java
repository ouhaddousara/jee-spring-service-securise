package ma.fstt.profils.service.dto;

import java.util.List;

/** The connected user as seen by GET /api/auth/me. */
public record MoiDto(String username, String email, List<String> profils, List<String> authorities) {
}
