package ma.fstt.profils.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import ma.fstt.profils.domain.Droit;
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.repository.DroitRepository;
import ma.fstt.profils.repository.ProfilRepository;
import ma.fstt.profils.repository.UtilisateurRepository;
import ma.fstt.profils.service.dto.ProfilDto;
import ma.fstt.profils.service.dto.ProfilSaisie;
import ma.fstt.profils.service.exception.ConflitException;
import ma.fstt.profils.service.exception.OperationInterditeException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import ma.fstt.profils.service.impl.ProfilServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProfilServiceImplTest {

    private ProfilRepository profils;
    private DroitRepository droits;
    private UtilisateurRepository utilisateurs;
    private ProfilServiceImpl service;

    @BeforeEach
    void preparer() {
        profils = mock(ProfilRepository.class);
        droits = mock(DroitRepository.class);
        utilisateurs = mock(UtilisateurRepository.class);
        ValidationSupport validation = new ValidationSupport(
                Validation.buildDefaultValidatorFactory().getValidator());
        service = new ProfilServiceImpl(profils, droits, utilisateurs, validation);
        when(profils.save(any(Profil.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static Profil profil(String nom, String... codesDroits) {
        Profil p = new Profil(nom, "description");
        p.remplacerDroits(java.util.Arrays.stream(codesDroits)
                .map(c -> new Droit(c, "d")).collect(java.util.stream.Collectors.toSet()));
        return p;
    }

    @Test
    void creerAssocieLesDroitsDemandes() {
        when(droits.findByCodeIn(any())).thenReturn(List.of(new Droit("USER_READ", "x"), new Droit("DROIT_READ", "x")));

        ProfilDto dto = service.creer(new ProfilSaisie("AUDITEUR", "Audit", List.of("USER_READ", "DROIT_READ")));

        assertThat(dto.nom()).isEqualTo("AUDITEUR");
        assertThat(dto.droits()).containsExactly("DROIT_READ", "USER_READ");
    }

    @Test
    void creerRefuseUnNomDejaPris() {
        when(profils.existsByNom("LECTEUR")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(new ProfilSaisie("LECTEUR", "x", List.of())))
                .isInstanceOf(ConflitException.class);
        verify(profils, never()).save(any());
    }

    @Test
    void creerRefuseUnDroitInconnu() {
        when(droits.findByCodeIn(any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.creer(new ProfilSaisie("AUDITEUR", "x", List.of("SUPER_POUVOIR"))))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessageContaining("SUPER_POUVOIR");
    }

    @Test
    void creerRefuseUnNomEnMinuscules() {
        assertThatThrownBy(() -> service.creer(new ProfilSaisie("auditeur", "x", List.of())))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void modifierRemplaceLesDroits() {
        Profil lecteur = profil("LECTEUR", "USER_READ");
        when(profils.findById(3L)).thenReturn(Optional.of(lecteur));
        when(droits.findByCodeIn(any())).thenReturn(List.of(new Droit("PROFIL_READ", "x")));

        ProfilDto dto = service.modifier(3L, new ProfilSaisie("LECTEUR", "Lecture", List.of("PROFIL_READ")));

        assertThat(dto.droits()).containsExactly("PROFIL_READ");
    }

    @Test
    void leProfilAdminNePeutPasEtreModifie() {
        when(profils.findById(1L)).thenReturn(Optional.of(profil("ADMIN", "USER_READ")));
        assertThatThrownBy(() -> service.modifier(1L, new ProfilSaisie("ADMIN", "x", List.of())))
                .isInstanceOf(OperationInterditeException.class);
        verify(profils, never()).save(any());
    }

    @Test
    void leProfilAdminNePeutPasEtreSupprime() {
        when(profils.findById(1L)).thenReturn(Optional.of(profil("ADMIN")));
        assertThatThrownBy(() -> service.supprimer(1L)).isInstanceOf(OperationInterditeException.class);
        verify(profils, never()).delete(any());
    }

    @Test
    void unProfilEncoreAttribueNePeutPasEtreSupprime() {
        when(profils.findById(3L)).thenReturn(Optional.of(profil("LECTEUR")));
        when(utilisateurs.existsByProfils_Id(any())).thenReturn(true);
        assertThatThrownBy(() -> service.supprimer(3L)).isInstanceOf(ConflitException.class);
        verify(profils, never()).delete(any());
    }

    @Test
    void unProfilLibreEstSupprime() {
        Profil libre = profil("TEMPORAIRE");
        when(profils.findById(4L)).thenReturn(Optional.of(libre));
        when(utilisateurs.existsByProfils_Id(any())).thenReturn(false);

        service.supprimer(4L);

        verify(profils).delete(libre);
    }

    @Test
    void trouverUnProfilInconnuEchoue() {
        when(profils.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.trouver(99L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void listerRenvoieLesProfilsAvecLeursDroitsTries() {
        when(profils.findAllByOrderByNomAsc()).thenReturn(List.of(profil("GESTIONNAIRE", "USER_WRITE", "USER_READ")));

        List<ProfilDto> liste = service.lister();

        assertThat(liste).hasSize(1);
        assertThat(liste.get(0).droits()).isEqualTo(List.of("USER_READ", "USER_WRITE"));
        assertThat(Set.copyOf(liste.get(0).droits())).hasSize(2);
    }
}
