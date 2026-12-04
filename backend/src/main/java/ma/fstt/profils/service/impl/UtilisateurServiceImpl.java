package ma.fstt.profils.service.impl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.domain.Utilisateur;
import ma.fstt.profils.repository.ProfilRepository;
import ma.fstt.profils.repository.UtilisateurRepository;
import ma.fstt.profils.service.Mappers;
import ma.fstt.profils.service.UtilisateurService;
import ma.fstt.profils.service.ValidationSupport;
import ma.fstt.profils.service.dto.UtilisateurCreation;
import ma.fstt.profils.service.dto.UtilisateurDto;
import ma.fstt.profils.service.dto.UtilisateurModification;
import ma.fstt.profils.service.exception.ConflitException;
import ma.fstt.profils.service.exception.OperationInterditeException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UtilisateurServiceImpl implements UtilisateurService {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UtilisateurRepository utilisateurs;
    private final ProfilRepository profils;
    private final PasswordEncoder encodeur;
    private final ValidationSupport validation;

    @Autowired
    public UtilisateurServiceImpl(UtilisateurRepository utilisateurs, ProfilRepository profils,
                                  PasswordEncoder encodeur, ValidationSupport validation) {
        this.utilisateurs = utilisateurs;
        this.profils = profils;
        this.encodeur = encodeur;
        this.validation = validation;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UtilisateurDto> lister() {
        return utilisateurs.findAllByOrderByUsernameAsc().stream().map(Mappers::versDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UtilisateurDto trouver(Long id) {
        return Mappers.versDto(charger(id));
    }

    @Override
    public UtilisateurDto creer(UtilisateurCreation demande) {
        validation.valider(demande);
        String username = normaliser(demande.username());
        String email = normaliser(demande.email());
        if (utilisateurs.existsByUsername(username)) {
            throw new ConflitException("Ce nom d'utilisateur existe déjà");
        }
        if (utilisateurs.existsByEmail(email)) {
            throw new ConflitException("Cette adresse e-mail est déjà utilisée");
        }
        Set<Profil> profilsDemandes = resoudreProfils(demande.profils());
        // Without this rule a GESTIONNAIRE (USER_WRITE) could create an ADMIN account: privilege escalation.
        if (!profilsDemandes.isEmpty() && !appelantEstAdmin()) {
            throw new OperationInterditeException("Seul un administrateur peut attribuer des profils");
        }
        Utilisateur utilisateur = new Utilisateur(username, email, encodeur.encode(demande.motDePasse()));
        utilisateur.setActif(demande.actif() == null || demande.actif());
        utilisateur.remplacerProfils(profilsDemandes);
        return Mappers.versDto(utilisateurs.save(utilisateur));
    }

    @Override
    public UtilisateurDto modifier(Long id, UtilisateurModification demande) {
        validation.valider(demande);
        Utilisateur utilisateur = charger(id);
        verifierPeutAgirSur(utilisateur);
        if (demande.email() != null) {
            String email = normaliser(demande.email());
            if (utilisateurs.existsByEmailAndIdNot(email, utilisateur.getId())) {
                throw new ConflitException("Cette adresse e-mail est déjà utilisée");
            }
            utilisateur.setEmail(email);
        }
        if (demande.motDePasse() != null) {
            utilisateur.setMotDePasse(encodeur.encode(demande.motDePasse()));
        }
        return Mappers.versDto(utilisateurs.save(utilisateur));
    }

    @Override
    public UtilisateurDto definirStatut(Long id, boolean actif) {
        Utilisateur utilisateur = charger(id);
        verifierPeutAgirSur(utilisateur);
        if (!actif && estAppelant(utilisateur)) {
            throw new OperationInterditeException("Vous ne pouvez pas désactiver votre propre compte");
        }
        utilisateur.setActif(actif);
        return Mappers.versDto(utilisateurs.save(utilisateur));
    }

    @Override
    public UtilisateurDto affecterProfils(Long id, List<String> noms) {
        Utilisateur utilisateur = charger(id);
        if (estAppelant(utilisateur)) {
            throw new OperationInterditeException("Vous ne pouvez pas modifier vos propres profils");
        }
        utilisateur.remplacerProfils(resoudreProfils(noms));
        return Mappers.versDto(utilisateurs.save(utilisateur));
    }

    @Override
    public void supprimer(Long id) {
        Utilisateur utilisateur = charger(id);
        if (estAppelant(utilisateur)) {
            throw new OperationInterditeException("Vous ne pouvez pas supprimer votre propre compte");
        }
        utilisateurs.delete(utilisateur);
    }

    // ----- helpers -------------------------------------------------------------------------

    private Utilisateur charger(Long id) {
        return utilisateurs.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    }

    private Set<Profil> resoudreProfils(List<String> noms) {
        if (noms == null || noms.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<String> demandes = noms.stream().map(String::trim).collect(Collectors.toCollection(LinkedHashSet::new));
        List<Profil> trouves = profils.findByNomIn(demandes);
        Set<String> nomsTrouves = trouves.stream().map(Profil::getNom).collect(Collectors.toSet());
        Set<String> manquants = new LinkedHashSet<>(demandes);
        manquants.removeAll(nomsTrouves);
        if (!manquants.isEmpty()) {
            throw new RessourceIntrouvableException("Profil inconnu : " + String.join(", ", manquants));
        }
        return new LinkedHashSet<>(trouves);
    }

    private void verifierPeutAgirSur(Utilisateur cible) {
        if (cible.estAdmin() && !appelantEstAdmin()) {
            throw new OperationInterditeException("Seul un administrateur peut agir sur un compte administrateur");
        }
    }

    private static String normaliser(String valeur) {
        return valeur.trim().toLowerCase(Locale.ROOT);
    }

    private static String nomAppelant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "" : auth.getName();
    }

    private static boolean estAppelant(Utilisateur utilisateur) {
        return utilisateur.getUsername().equals(nomAppelant());
    }

    private static boolean appelantEstAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> ROLE_ADMIN.equals(a.getAuthority()));
    }
}
