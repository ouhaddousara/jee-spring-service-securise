package ma.fstt.profils.service;

import java.util.List;
import ma.fstt.profils.domain.Droit;
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.domain.Utilisateur;
import ma.fstt.profils.service.dto.DroitDto;
import ma.fstt.profils.service.dto.ProfilDto;
import ma.fstt.profils.service.dto.UtilisateurDto;

/**
 * Explicit entity-to-DTO mapping. Entities never leave the service layer, so lazy collections
 * are only touched inside a transaction and the password hash cannot leak.
 */
public final class Mappers {

    private Mappers() {
    }

    public static UtilisateurDto versDto(Utilisateur u) {
        List<String> profils = u.getProfils().stream().map(Profil::getNom).sorted().toList();
        String date = u.getDateCreation() == null ? null : u.getDateCreation().toString();
        return new UtilisateurDto(u.getId(), u.getUsername(), u.getEmail(), u.isActif(), date, profils);
    }

    public static ProfilDto versDto(Profil p) {
        List<String> droits = p.getDroits().stream().map(Droit::getCode).sorted().toList();
        return new ProfilDto(p.getId(), p.getNom(), p.getDescription(), droits);
    }

    public static DroitDto versDto(Droit d) {
        return new DroitDto(d.getId(), d.getCode(), d.getDescription());
    }
}
