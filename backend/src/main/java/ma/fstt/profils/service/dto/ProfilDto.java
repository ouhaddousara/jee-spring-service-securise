package ma.fstt.profils.service.dto;

import java.util.List;

/** Read model of a profile with the codes of its rights. */
public record ProfilDto(Long id, String nom, String description, List<String> droits) {
}
