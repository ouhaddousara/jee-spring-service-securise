package ma.fstt.profils.service;

import java.util.List;
import ma.fstt.profils.service.dto.UtilisateurCreation;
import ma.fstt.profils.service.dto.UtilisateurDto;
import ma.fstt.profils.service.dto.UtilisateurModification;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * User management. Authorization is declared here, on the interface, so it applies to every
 * caller (GraphQL today, anything else tomorrow): second level of the two-level authorization
 * (the first level being the URL rules of the filter chain).
 */
public interface UtilisateurService {

    @PreAuthorize("hasAuthority('USER_READ')")
    List<UtilisateurDto> lister();

    @PreAuthorize("hasAuthority('USER_READ')")
    UtilisateurDto trouver(Long id);

    @PreAuthorize("hasAuthority('USER_WRITE')")
    UtilisateurDto creer(UtilisateurCreation demande);

    @PreAuthorize("hasAuthority('USER_WRITE')")
    UtilisateurDto modifier(Long id, UtilisateurModification demande);

    @PreAuthorize("hasAuthority('USER_WRITE')")
    UtilisateurDto definirStatut(Long id, boolean actif);

    @PreAuthorize("hasRole('ADMIN')")
    UtilisateurDto affecterProfils(Long id, List<String> noms);

    @PreAuthorize("hasRole('ADMIN')")
    void supprimer(Long id);
}
