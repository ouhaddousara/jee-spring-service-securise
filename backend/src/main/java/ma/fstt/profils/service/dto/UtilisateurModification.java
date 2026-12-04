package ma.fstt.profils.service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Input of the updateUser GraphQL mutation. A null field means "leave unchanged". */
public record UtilisateurModification(
        @Email(message = "n'est pas une adresse e-mail valide")
        @Size(min = 5, max = 150, message = "doit contenir entre 5 et 150 caractères")
        String email,

        @Size(min = 12, max = 64, message = "doit contenir entre 12 et 64 caractères")
        String motDePasse) {
}
