package ma.fstt.profils.service.impl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import ma.fstt.profils.domain.Droit;
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.repository.DroitRepository;
import ma.fstt.profils.repository.ProfilRepository;
import ma.fstt.profils.repository.UtilisateurRepository;
import ma.fstt.profils.service.Mappers;
import ma.fstt.profils.service.ProfilService;
import ma.fstt.profils.service.ValidationSupport;
import ma.fstt.profils.service.dto.ProfilDto;
import ma.fstt.profils.service.dto.ProfilSaisie;
import ma.fstt.profils.service.exception.ConflitException;
import ma.fstt.profils.service.exception.OperationInterditeException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProfilServiceImpl implements ProfilService {

    private final ProfilRepository profils;
    private final DroitRepository droits;
    private final UtilisateurRepository utilisateurs;
    private final ValidationSupport validation;

    @Autowired
    public ProfilServiceImpl(ProfilRepository profils, DroitRepository droits,
                             UtilisateurRepository utilisateurs, ValidationSupport validation) {
        this.profils = profils;
        this.droits = droits;
        this.utilisateurs = utilisateurs;
        this.validation = validation;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfilDto> lister() {
        return profils.findAllByOrderByNomAsc().stream().map(Mappers::versDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProfilDto trouver(Long id) {
        return Mappers.versDto(charger(id));
    }

    @Override
    public ProfilDto creer(ProfilSaisie saisie) {
        validation.valider(saisie);
        String nom = saisie.nom().trim();
        if (profils.existsByNom(nom)) {
            throw new ConflitException("Un profil porte déjà ce nom");
        }
        Profil profil = new Profil(nom, saisie.description().trim());
        profil.remplacerDroits(resoudreDroits(saisie.droits()));
        return Mappers.versDto(profils.save(profil));
    }

    @Override
    public ProfilDto modifier(Long id, ProfilSaisie saisie) {
        validation.valider(saisie);
        Profil profil = charger(id);
        refuserSiAdmin(profil, "Le profil ADMIN ne peut pas être modifié");
        String nom = saisie.nom().trim();
        if (profils.existsByNomAndIdNot(nom, profil.getId())) {
            throw new ConflitException("Un profil porte déjà ce nom");
        }
        profil.setNom(nom);
        profil.setDescription(saisie.description().trim());
        profil.remplacerDroits(resoudreDroits(saisie.droits()));
        return Mappers.versDto(profils.save(profil));
    }

    @Override
    public void supprimer(Long id) {
        Profil profil = charger(id);
        refuserSiAdmin(profil, "Le profil ADMIN ne peut pas être supprimé");
        if (utilisateurs.existsByProfils_Id(profil.getId())) {
            throw new ConflitException("Ce profil est encore attribué à des utilisateurs");
        }
        profils.delete(profil);
    }

    private Profil charger(Long id) {
        return profils.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Profil introuvable"));
    }

    private static void refuserSiAdmin(Profil profil, String message) {
        if (profil.estAdmin()) {
            throw new OperationInterditeException(message);
        }
    }

    private Set<Droit> resoudreDroits(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<String> demandes = codes.stream().map(String::trim).collect(Collectors.toCollection(LinkedHashSet::new));
        List<Droit> trouves = droits.findByCodeIn(demandes);
        Set<String> codesTrouves = trouves.stream().map(Droit::getCode).collect(Collectors.toSet());
        Set<String> manquants = new LinkedHashSet<>(demandes);
        manquants.removeAll(codesTrouves);
        if (!manquants.isEmpty()) {
            throw new RessourceIntrouvableException("Droit inconnu : " + String.join(", ", manquants));
        }
        return new LinkedHashSet<>(trouves);
    }
}
