package ma.fstt.profils.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import ma.fstt.profils.config.CorsConfig;
import ma.fstt.profils.config.JwtConfig;
import ma.fstt.profils.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The real filter chain (URL rules, JWT validation, CORS) exercised through MockMvc, with tokens
 * produced by the real TokenService. No database and no Jersey: the controllers are stubs.
 */
@WebMvcTest(controllers = StubApiController.class)
@Import({SecurityConfig.class, JwtConfig.class, CorsConfig.class})
@TestPropertySource(properties = {
        "app.jwt.secret=0123456789abcdef0123456789abcdef-secret-de-test",
        "app.jwt.expiration-minutes=30",
        "app.cors.allowed-origins=http://localhost:4200"
})
class SecurityRulesTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef-secret-de-test";
    private static final String AUTRE_SECRET = "ffffffffffffffffffffffffffffffff-autre-secret";
    private static final String ORIGINE = "http://localhost:4200";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder encodeur;

    private String bearer(String... autorites) {
        return "Bearer " + jeton(encodeur, Clock.systemUTC(), autorites);
    }

    private static String jeton(JwtEncoder encodeur, Clock horloge, String... autorites) {
        List<SimpleGrantedAuthority> liste = Arrays.stream(autorites).map(SimpleGrantedAuthority::new).toList();
        TokenService service = new TokenService(encodeur, new JwtProperties(SECRET, 30), horloge);
        return service.emettre(UsernamePasswordAuthenticationToken.authenticated("sara", "n/a", liste)).valeur();
    }

    // ----- authentication ----------------------------------------------------------------

    @Test
    void sansJetonUneRessourceProtegeeRepond401() throws Exception {
        mvc.perform(get("/api/droits")).andExpect(status().isUnauthorized());
    }

    @Test
    void leLoginEstPublic() throws Exception {
        mvc.perform(post("/api/auth/login")).andExpect(status().isOk());
    }

    @Test
    void unJetonSigneAvecUneAutreCleRepond401() throws Exception {
        JwtEncoder autre = new NimbusJwtEncoder(new ImmutableSecret<>(JwtKeys.cle(AUTRE_SECRET)));
        String faux = jeton(autre, Clock.systemUTC(), "DROIT_READ");
        mvc.perform(get("/api/droits").header("Authorization", "Bearer " + faux))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unJetonExpireRepond401() throws Exception {
        Clock passe = Clock.fixed(Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC);
        String expire = jeton(encodeur, passe, "DROIT_READ");
        mvc.perform(get("/api/droits").header("Authorization", "Bearer " + expire))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unJetonAlatereRepond401() throws Exception {
        mvc.perform(get("/api/droits").header("Authorization", bearer("DROIT_READ") + "x"))
                .andExpect(status().isUnauthorized());
    }

    // ----- authorization (first level) ---------------------------------------------------

    @Test
    void avecLeDroitRequisOnPasse() throws Exception {
        mvc.perform(get("/api/droits").header("Authorization", bearer("DROIT_READ")))
                .andExpect(status().isOk());
    }

    @Test
    void sansLeDroitRequisOnRepond403() throws Exception {
        mvc.perform(get("/api/droits").header("Authorization", bearer("USER_READ")))
                .andExpect(status().isForbidden());
    }

    @Test
    void lectureDesProfilsNeDonnePasLEcriture() throws Exception {
        String lecture = bearer("PROFIL_READ");
        mvc.perform(get("/api/profils").header("Authorization", lecture)).andExpect(status().isOk());
        mvc.perform(post("/api/profils").header("Authorization", lecture)).andExpect(status().isForbidden());
        mvc.perform(put("/api/profils/1").header("Authorization", lecture)).andExpect(status().isForbidden());
    }

    @Test
    void ecritureDesProfilsAvecLeDroitDEcriture() throws Exception {
        String ecriture = bearer("PROFIL_WRITE");
        mvc.perform(post("/api/profils").header("Authorization", ecriture)).andExpect(status().isOk());
        mvc.perform(put("/api/profils/1").header("Authorization", ecriture)).andExpect(status().isOk());
    }

    @Test
    void unRoleSansLeDroitCorrespondantNeSuffitPas() throws Exception {
        mvc.perform(get("/api/droits").header("Authorization", bearer("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void toutCheminNonDeclareEstFermeMemePourUnJetonValide() throws Exception {
        mvc.perform(get("/api/inconnu").header("Authorization",
                bearer("ROLE_ADMIN", "USER_READ", "USER_WRITE", "PROFIL_READ", "PROFIL_WRITE", "DROIT_READ")))
                .andExpect(status().isForbidden());
    }

    @Test
    void graphqlExigeUneAuthentificationMaisPasUnDroitParticulier() throws Exception {
        mvc.perform(post("/graphql")).andExpect(status().isUnauthorized());
        mvc.perform(post("/graphql").header("Authorization", bearer())).andExpect(status().isOk());
    }

    @Test
    void moiExigeUneAuthentification() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", bearer())).andExpect(status().isOk());
    }

    // ----- CORS --------------------------------------------------------------------------

    @Test
    void laRequetePreliminaireDeLOrigineAutoriseeEstAcceptee() throws Exception {
        mvc.perform(options("/api/profils")
                        .header("Origin", ORIGINE)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ORIGINE));
    }

    @Test
    void laRequetePreliminaireDUneOrigineInconnueEstRefusee() throws Exception {
        mvc.perform(options("/api/profils")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void uneReponseNeRepeteJamaisUneOrigineNonAutorisee() throws Exception {
        mvc.perform(get("/api/droits")
                        .header("Origin", "http://evil.example")
                        .header("Authorization", bearer("DROIT_READ")))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void lOrigineAutoriseeRecoitSonOrigineExacteSansCookiesNiJoker() throws Exception {
        mvc.perform(get("/api/droits")
                        .header("Origin", ORIGINE)
                        .header("Authorization", bearer("DROIT_READ")))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ORIGINE))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    // ----- headers -----------------------------------------------------------------------

    @Test
    void lesReponsesPortentLesEntetesDeSecurite() throws Exception {
        mvc.perform(get("/api/droits").header("Authorization", bearer("DROIT_READ")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().exists("Cache-Control"));
    }
}
