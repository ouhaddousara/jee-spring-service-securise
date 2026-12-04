package ma.fstt.profils.service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Input of the createUser GraphQL mutation. */
public record UtilisateurCreation(
        @NotBlank(message = "est obligatoire")
        @Size(min = 3, max = 50, message = "doit contenir entre 3 et 50 caractères")
        @Pattern(regexp = "[A-Za-z0-9._-]*", message = "ne peut contenir que des lettres, chiffres, point, tiret et tiret bas")
        String username,

        @NotBlank(message = "est obligatoire")
        @Email(message = "n'est pas une adresse e-mail valide")
        @Size(max = 150, message = "est trop long")
        String email,

        @NotBlank(message = "est obligatoire")
        @Size(min = 12, max = 64, message = "doit contenir entre 12 et 64 caractères")
        String motDePasse,

        Boolean actif,

        List<String> profils) {
}
