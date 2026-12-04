package ma.fstt.profils.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Contract: no method of the service layer may be added without an authorization rule. The only
 * exception is {@code AuthService.login}, which is public by nature.
 */
class ServiceSecurityContractTest {

    private static List<String> methodesSansRegle(Class<?> interfaceService) {
        List<String> sansRegle = new ArrayList<>();
        for (Method m : interfaceService.getDeclaredMethods()) {
            if (m.getAnnotation(PreAuthorize.class) == null) {
                sansRegle.add(interfaceService.getSimpleName() + "." + m.getName());
            }
        }
        return sansRegle;
    }

    @Test
    void utilisateurServiceEstEntierementProtege() {
        assertThat(methodesSansRegle(UtilisateurService.class)).isEmpty();
    }

    @Test
    void profilServiceEstEntierementProtege() {
        assertThat(methodesSansRegle(ProfilService.class)).isEmpty();
    }

    @Test
    void droitServiceEstEntierementProtege() {
        assertThat(methodesSansRegle(DroitService.class)).isEmpty();
    }

    @Test
    void seulLoginEstPublicDansAuthService() {
        assertThat(methodesSansRegle(AuthService.class)).containsExactly("AuthService.login");
    }

    @Test
    void lesOperationsSensiblesExigentLeRoleAdmin() throws NoSuchMethodException {
        Method affecter = UtilisateurService.class.getMethod("affecterProfils", Long.class, List.class);
        Method supprimer = UtilisateurService.class.getMethod("supprimer", Long.class);
        assertThat(affecter.getAnnotation(PreAuthorize.class).value()).contains("hasRole('ADMIN')");
        assertThat(supprimer.getAnnotation(PreAuthorize.class).value()).contains("hasRole('ADMIN')");
    }
}
