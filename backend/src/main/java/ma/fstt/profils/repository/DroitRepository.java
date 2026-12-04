package ma.fstt.profils.repository;

import java.util.Collection;
import java.util.List;
import ma.fstt.profils.domain.Droit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DroitRepository extends JpaRepository<Droit, Long> {

    List<Droit> findAllByOrderByCodeAsc();

    List<Droit> findByCodeIn(Collection<String> codes);
}
