package ma.fstt.profils.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/login. The size caps bound the cost of a hostile request. */
public record LoginRequest(
        @NotBlank(message = "est obligatoire")
        @Size(max = 50, message = "est trop long")
        String username,

        @NotBlank(message = "est obligatoire")
        @Size(max = 128, message = "est trop long")
        String password) {
}
