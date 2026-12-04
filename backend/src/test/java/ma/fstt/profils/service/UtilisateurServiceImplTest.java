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
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.domain.Utilisateur;
import ma.fstt.profils.repository.ProfilRepository;
import ma.fstt.profils.repository.UtilisateurRepository;
import ma.fstt.profils.service.dto.UtilisateurCreation;
import ma.fstt.profils.service.dto.UtilisateurDto;
import ma.fstt.profils.service.dto.UtilisateurModification;
import ma.fstt.profils.service.exception.ConflitException;
import ma.fstt.profils.service.exception.OperationInterditeException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import ma.fstt.profils.service.impl.UtilisateurServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Business rules of the user service, without Spring and without a database. The
 * {@code @PreAuthorize} rules are not active here; they are covered by ServiceSecurityContractTest
 * and SecurityRulesTest.
 */
class UtilisateurServiceImplTest {

    private static final String MOT_DE_PASSE = "un-mot-de-passe-long-1";

    private UtilisateurRepository utilisateurs;
    private ProfilRepository profils;
    private BCryptPasswordEncoder encodeur;
    private UtilisateurServiceImpl service;

    @BeforeEach
    void preparer() {
        utilisateurs = mock(UtilisateurRepository.class);
        profils = mock(ProfilRepository.class);
        encodeur = new BCryptPasswordEncoder(4); // low cost: tests stay fast
        ValidationSupport validation = new ValidationSupport(
                Validation.buildDefaultValidatorFactory().getValidator());
        service = new UtilisateurServiceImpl(utilisateurs, profils, encodeur, validation);
        when(utilisateurs.save(any(Utilisateur.class))).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    private static void connecter(String nom, String... autorites) {
        List<SimpleGrantedAuthority> liste = java.util.Arrays.stream(autorites).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.setContext(new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(nom, "n/a", liste)));
    }

    private static Utilisateur existant(String username, String... nomsProfils) {
        Utilisateur u = new Utilisateur(username, username + "@exemple.ma", "hache");
        u.remplacerProfils(java.util.Arrays.stream(nomsProfils)
                .map(n -> new Profil(n, "description")).collect(java.util.stream.Collectors.toSet()));
        return u;
    }

    private static UtilisateurCreation creation(String username, List<String> nomsProfils) {
        return new UtilisateurCreation(username, username + "@exemple.ma", MOT_DE_PASSE, null, nomsProfils);
    }

    // ----- creation ----------------------------------------------------------------------

    @Test
    void creerHacheLeMotDePasseNormaliseLeNomEtActiveLeCompte() {
        connecter("gestionnaire", "ROLE_GESTIONNAIRE", "USER_WRITE");

        UtilisateurDto dto = service.creer(creation("Sara.O", null));

        assertThat(dto.username()).isEqualTo("sara.o");
        assertThat(dto.actif()).isTrue();
        org.mockito.ArgumentCaptor<Utilisateur> capture = org.mockito.ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurs).save(capture.capture());
        String hache = capture.getValue().getMotDePasse();
        assertThat(hache).isNotEqualTo(MOT_DE_PASSE);
        assertThat(encodeur.matches(MOT_DE_PASSE, hache)).isTrue();
    }

    @Test
    void creerRefuseUnNomDejaPris() {
        when(utilisateurs.existsByUsername("sara")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(creation("sara", null))).isInstanceOf(ConflitException.class);
        verify(utilisateurs, never()).save(any());
    }

    @Test
    void creerRefuseUnEmailDejaPris() {
        when(utilisateurs.existsByEmail("sara@exemple.ma")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(creation("sara", null))).isInstanceOf(ConflitException.class);
    }

    @Test
    void creerRefuseUnMotDePasseTropCourt() {
        UtilisateurCreation court = new UtilisateurCreation("sara", "sara@exemple.ma", "court", null, null);
        assertThatThrownBy(() -> service.creer(court)).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void creerRefuseUnProfilInconnu() {
        connecter("admin", "ROLE_ADMIN", "USER_WRITE");
        when(profils.findByNomIn(any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.creer(creation("sara", List.of("FANTOME"))))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessageContaining("FANTOME");
    }

    @Test
    void unGestionnaireNePeutPasAttribuerDeProfilALaCreation() {
        connecter("gestionnaire", "ROLE_GESTIONNAIRE", "USER_WRITE");
        when(profils.findByNomIn(any())).thenReturn(List.of(new Profil("ADMIN", "x")));
        assertThatThrownBy(() -> service.creer(creation("sara", List.of("ADMIN"))))
                .isInstanceOf(OperationInterditeException.class);
        verify(utilisateurs, never()).save(any());
    }

    @Test
    void unAdminPeutAttribuerUnProfilALaCreation() {
        connecter("admin", "ROLE_ADMIN", "USER_WRITE");
        when(profils.findByNomIn(any())).thenReturn(List.of(new Profil("LECTEUR", "x")));

        UtilisateurDto dto = service.creer(creation("sara", List.of("LECTEUR")));

        assertThat(dto.profils()).containsExactly("LECTEUR");
    }

    // ----- modification ------------------------------------------------------------------

    @Test
    void modifierChangeLEmailEtRehacheLeMotDePasse() {
        connecter("gestionnaire", "ROLE_GESTIONNAIRE", "USER_WRITE");
        Utilisateur sara = existant("sara");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(sara));

        UtilisateurDto dto = service.modifier(1L,
                new UtilisateurModification("Nouveau@Exemple.ma", "un-autre-mot-de-passe-2"));

        assertThat(dto.email()).isEqualTo("nouveau@exemple.ma");
        assertThat(encodeur.matches("un-autre-mot-de-passe-2", sara.getMotDePasse())).isTrue();
    }

    @Test
    void modifierSansChampLaisseLeMotDePasseIntact() {
        connecter("gestionnaire", "ROLE_GESTIONNAIRE", "USER_WRITE");
        Utilisateur sara = existant("sara");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(sara));

        service.modifier(1L, new UtilisateurModification(null, null));

        assertThat(sara.getMotDePasse()).isEqualTo("hache");
    }

    @Test
    void modifierRefuseUnEmailDejaUtiliseParUnAutre() {
        connecter("gestionnaire", "ROLE_GESTIONNAIRE", "USER_WRITE");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(existant("sara")));
        when(utilisateurs.existsByEmailAndIdNot(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.modifier(1L, new UtilisateurModification("pris@exemple.ma", null)))
                .isInstanceOf(ConflitException.class);
    }

    @Test
    void unGestionnaireNePeutPasModifierUnCompteAdmin() {
        connecter("gestionnaire", "ROLE_GESTIONNAIRE", "USER_WRITE");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(existant("admin", "ADMIN")));

        assertThatThrownBy(() -> service.modifier(1L, new UtilisateurModification(null, "un-autre-mot-de-passe-2")))
                .isInstanceOf(OperationInterditeException.class);
        verify(utilisateurs, never()).save(any());
    }

    @Test
    void modifierUnUtilisateurInconnuEchoue() {
        connecter("admin", "ROLE_ADMIN", "USER_WRITE");
        when(utilisateurs.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.modifier(99L, new UtilisateurModification(null, null)))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    // ----- statut, profils, suppression --------------------------------------------------

    @Test
    void onNePeutPasDesactiverSonPropreCompte() {
        connecter("admin", "ROLE_ADMIN", "USER_WRITE");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(existant("admin", "ADMIN")));

        assertThatThrownBy(() -> service.definirStatut(1L, false)).isInstanceOf(OperationInterditeException.class);
    }

    @Test
    void onPeutDesactiverUnAutreCompte() {
        connecter("admin", "ROLE_ADMIN", "USER_WRITE");
        Utilisateur sara = existant("sara");
        when(utilisateurs.findById(2L)).thenReturn(Optional.of(sara));

        UtilisateurDto dto = service.definirStatut(2L, false);

        assertThat(dto.actif()).isFalse();
    }

    @Test
    void onNePeutPasModifierSesPropresProfils() {
        connecter("admin", "ROLE_ADMIN");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(existant("admin", "ADMIN")));

        assertThatThrownBy(() -> service.affecterProfils(1L, List.of("LECTEUR")))
                .isInstanceOf(OperationInterditeException.class);
    }

    @Test
    void affecterProfilsRemplaceLesProfilsDUnAutreCompte() {
        connecter("admin", "ROLE_ADMIN");
        when(utilisateurs.findById(2L)).thenReturn(Optional.of(existant("sara", "LECTEUR")));
        when(profils.findByNomIn(any())).thenReturn(List.of(new Profil("GESTIONNAIRE", "x")));

        UtilisateurDto dto = service.affecterProfils(2L, List.of("GESTIONNAIRE"));

        assertThat(dto.profils()).containsExactly("GESTIONNAIRE");
    }

    @Test
    void onNePeutPasSupprimerSonPropreCompte() {
        connecter("admin", "ROLE_ADMIN");
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(existant("admin", "ADMIN")));

        assertThatThrownBy(() -> service.supprimer(1L)).isInstanceOf(OperationInterditeException.class);
        verify(utilisateurs, never()).delete(any());
    }

    @Test
    void supprimerUnAutreCompteLeSupprime() {
        connecter("admin", "ROLE_ADMIN");
        Utilisateur sara = existant("sara");
        when(utilisateurs.findById(2L)).thenReturn(Optional.of(sara));

        service.supprimer(2L);

        verify(utilisateurs).delete(sara);
    }

    @Test
    void listerRenvoieLesDtoSansMotDePasse() {
        when(utilisateurs.findAllByOrderByUsernameAsc()).thenReturn(List.of(existant("sara", "LECTEUR")));

        List<UtilisateurDto> liste = service.lister();

        assertThat(liste).hasSize(1);
        assertThat(liste.get(0).toString()).doesNotContain("hache");
    }
}
