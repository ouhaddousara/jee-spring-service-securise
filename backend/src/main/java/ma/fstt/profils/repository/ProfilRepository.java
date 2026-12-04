package ma.fstt.profils.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import ma.fstt.profils.domain.Profil;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfilRepository extends JpaRepository<Profil, Long> {

    // Rights are always needed with a profile: fetch them in the same query (no lazy loading later).
    @EntityGraph(attributePaths = "droits")
    List<Profil> findAllByOrderByNomAsc();

    @Override
    @EntityGraph(attributePaths = "droits")
    Optional<Profil> findById(Long id);

    Optional<Profil> findByNom(String nom);

    List<Profil> findByNomIn(Collection<String> noms);

    boolean existsByNom(String nom);

    boolean existsByNomAndIdNot(String nom, Long id);
}
