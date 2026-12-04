package ma.fstt.profils.config;

import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.domain.Utilisateur;
import ma.fstt.profils.repository.ProfilRepository;
import ma.fstt.profils.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.Set;

/**
 * Creates the three demonstration accounts at startup when their passwords are supplied through
 * environment variables. Existing accounts are never touched, so a restart changes nothing.
 */
@Component
@EnableConfigurationProperties(BootstrapProperties.class)
public class BootstrapUtilisateurs implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(BootstrapUtilisateurs.class);
    private static final int LONGUEUR_MIN = 12;

    private final BootstrapProperties proprietes;
    private final UtilisateurRepository utilisateurs;
    private final ProfilRepository profils;
    private final PasswordEncoder encodeur;

    @Autowired
    public BootstrapUtilisateurs(BootstrapProperties proprietes, UtilisateurRepository utilisateurs,
                                 ProfilRepository profils, PasswordEncoder encodeur) {
        this.proprietes = proprietes;
        this.utilisateurs = utilisateurs;
        this.profils = profils;
        this.encodeur = encodeur;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!proprietes.enabled()) {
            return;
        }
        creer("admin", "admin@profils.local", Profil.ADMIN, proprietes.adminPassword());
        creer("gestionnaire", "gestionnaire@profils.local", "GESTIONNAIRE", proprietes.gestionnairePassword());
        creer("lecteur", "lecteur@profils.local", "LECTEUR", proprietes.lecteurPassword());
    }

    private void creer(String username, String email, String nomProfil, String motDePasse) {
        if (motDePasse == null || motDePasse.isBlank()) {
            LOG.info("Compte '{}' non créé : aucun mot de passe fourni", username);
            return;
        }
        if (utilisateurs.existsByUsername(username)) {
            LOG.info("Compte '{}' déjà présent : inchangé", username);
            return;
        }
        if (motDePasse.length() < LONGUEUR_MIN) {
            throw new IllegalStateException("Le mot de passe initial de '" + username + "' doit contenir au moins "
                    + LONGUEUR_MIN + " caractères");
        }
        Profil profil = profils.findByNom(nomProfil)
                .orElseThrow(() -> new IllegalStateException("Profil de départ manquant : " + nomProfil));
        Utilisateur utilisateur = new Utilisateur(username, email, encodeur.encode(motDePasse));
        utilisateur.remplacerProfils(Set.of(profil));
        utilisateurs.save(utilisateur);
        LOG.info("Compte '{}' créé avec le profil {}", username, nomProfil);
    }
}
