package ma.fstt.profils.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Pure logic: tokens are issued and verified with the real Nimbus classes, no Spring context. */
class TokenServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef-secret-de-test";
    private static final String AUTRE_SECRET = "ffffffffffffffffffffffffffffffff-autre-secret";

    private final JwtProperties proprietes = new JwtProperties(SECRET, 30);

    private TokenService service(String secret, Clock horloge) {
        NimbusJwtEncoder encodeur = new NimbusJwtEncoder(new ImmutableSecret<>(JwtKeys.cle(secret)));
        return new TokenService(encodeur, proprietes, horloge);
    }

    private JwtDecoder decodeur(String secret) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(JwtKeys.cle(secret))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenService.ISSUER));
        return decodeur;
    }

    private Authentication sara() {
        return UsernamePasswordAuthenticationToken.authenticated("sara", "n/a",
                List.of(new SimpleGrantedAuthority("USER_READ"), new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void unJetonEmisSeDecodeAvecSonSujetSesAutoritesEtSonEmetteur() {
        JetonEmis jeton = service(SECRET, Clock.systemUTC()).emettre(sara());

        Jwt jwt = decodeur(SECRET).decode(jeton.valeur());

        assertThat(jwt.getSubject()).isEqualTo("sara");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(TokenService.ISSUER);
        assertThat(jwt.getClaimAsStringList(TokenService.CLAIM_AUTHORITIES))
                .containsExactly("ROLE_ADMIN", "USER_READ");
        assertThat(jeton.expireDansSecondes()).isEqualTo(30 * 60);
    }

    @Test
    void unJetonExpireEstRefuse() {
        Clock passe = Clock.fixed(Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC);
        JetonEmis jeton = service(SECRET, passe).emettre(sara());

        assertThatThrownBy(() -> decodeur(SECRET).decode(jeton.valeur())).isInstanceOf(JwtException.class);
    }

    @Test
    void unJetonSigneAvecUneAutreCleEstRefuse() {
        JetonEmis jeton = service(AUTRE_SECRET, Clock.systemUTC()).emettre(sara());

        assertThatThrownBy(() -> decodeur(SECRET).decode(jeton.valeur())).isInstanceOf(JwtException.class);
    }

    @Test
    void unJetonAltereEstRefuse() {
        JetonEmis jeton = service(SECRET, Clock.systemUTC()).emettre(sara());

        assertThatThrownBy(() -> decodeur(SECRET).decode(jeton.valeur() + "x")).isInstanceOf(JwtException.class);
    }

    @Test
    void uneCleTropCourteOuAbsenteEstRefuseeAuDemarrage() {
        assertThatThrownBy(() -> JwtKeys.cle("court")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> JwtKeys.cle(null)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> JwtKeys.cle("   ")).isInstanceOf(IllegalStateException.class);
    }
}
