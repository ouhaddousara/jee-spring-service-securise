package ma.fstt.profils.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Input to create or update a profile. */
public record ProfilSaisie(
        @NotBlank(message = "est obligatoire")
        @Pattern(regexp = "[A-Z][A-Z0-9_]{1,49}", message = "doit être en majuscules (lettres, chiffres, tiret bas), 2 à 50 caractères")
        String nom,

        @NotBlank(message = "est obligatoire")
        @Size(max = 255, message = "est trop long")
        String description,

        List<String> droits) {
}
