package ma.fstt.profils.service;

import java.util.List;
import ma.fstt.profils.service.dto.DroitDto;
import org.springframework.security.access.prepost.PreAuthorize;

/** Read-only access to the catalogue of rights (rights are reference data, created by migrations). */
public interface DroitService {

    @PreAuthorize("hasAuthority('DROIT_READ')")
    List<DroitDto> lister();
}
