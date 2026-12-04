package ma.fstt.profils.service.dto;

import java.util.List;

/** Read model of a user. It never carries the password hash. */
public record UtilisateurDto(
        Long id,
        String username,
        String email,
        boolean actif,
        String dateCreation,
        List<String> profils) {
}
