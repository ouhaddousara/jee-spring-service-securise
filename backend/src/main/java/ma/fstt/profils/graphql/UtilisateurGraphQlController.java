package ma.fstt.profils.graphql;

import java.util.List;
import ma.fstt.profils.service.UtilisateurService;
import ma.fstt.profils.service.dto.UtilisateurCreation;
import ma.fstt.profils.service.dto.UtilisateurDto;
import ma.fstt.profils.service.dto.UtilisateurModification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/** User management over GraphQL (step 7). Every method delegates to the secured service layer. */
@Controller
public class UtilisateurGraphQlController {

    private final UtilisateurService utilisateurs;

    @Autowired
    public UtilisateurGraphQlController(UtilisateurService utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @QueryMapping
    public List<UtilisateurDto> utilisateurs() {
        return utilisateurs.lister();
    }

    @QueryMapping
    public UtilisateurDto utilisateur(@Argument Long id) {
        return utilisateurs.trouver(id);
    }

    @MutationMapping
    public UtilisateurDto creerUtilisateur(@Argument UtilisateurCreation input) {
        return utilisateurs.creer(input);
    }

    @MutationMapping
    public UtilisateurDto modifierUtilisateur(@Argument Long id, @Argument UtilisateurModification input) {
        return utilisateurs.modifier(id, input);
    }

    @MutationMapping
    public UtilisateurDto definirStatutUtilisateur(@Argument Long id, @Argument boolean actif) {
        return utilisateurs.definirStatut(id, actif);
    }

    @MutationMapping
    public UtilisateurDto affecterProfils(@Argument Long id, @Argument List<String> profils) {
        return utilisateurs.affecterProfils(id, profils);
    }

    @MutationMapping
    public boolean supprimerUtilisateur(@Argument Long id) {
        utilisateurs.supprimer(id);
        return true;
    }
}
