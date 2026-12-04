package ma.fstt.profils.service;

import java.util.List;
import ma.fstt.profils.service.dto.ProfilDto;
import ma.fstt.profils.service.dto.ProfilSaisie;
import org.springframework.security.access.prepost.PreAuthorize;

/** Profile management (profiles and the rights they grant). */
public interface ProfilService {

    @PreAuthorize("hasAuthority('PROFIL_READ')")
    List<ProfilDto> lister();

    @PreAuthorize("hasAuthority('PROFIL_READ')")
    ProfilDto trouver(Long id);

    @PreAuthorize("hasAuthority('PROFIL_WRITE')")
    ProfilDto creer(ProfilSaisie saisie);

    @PreAuthorize("hasAuthority('PROFIL_WRITE')")
    ProfilDto modifier(Long id, ProfilSaisie saisie);

    @PreAuthorize("hasAuthority('PROFIL_WRITE')")
    void supprimer(Long id);
}
