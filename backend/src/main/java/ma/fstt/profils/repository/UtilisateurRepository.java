package ma.fstt.profils.repository;

import java.util.List;
import java.util.Optional;
import ma.fstt.profils.domain.Utilisateur;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** Used at login: profiles and their rights are loaded in one query. */
    @EntityGraph(attributePaths = {"profils", "profils.droits"})
    Optional<Utilisateur> findWithProfilsByUsername(String username);

    @EntityGraph(attributePaths = "profils")
    List<Utilisateur> findAllByOrderByUsernameAsc();

    @Override
    @EntityGraph(attributePaths = "profils")
    Optional<Utilisateur> findById(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByProfils_Id(Long profilId);
}
