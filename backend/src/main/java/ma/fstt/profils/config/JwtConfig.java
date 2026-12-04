package ma.fstt.profils.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import javax.crypto.SecretKey;
import ma.fstt.profils.security.JwtKeys;
import ma.fstt.profils.security.JwtProperties;
import ma.fstt.profils.security.TokenService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Signing (issuing) and verification (resource server) of access tokens, both HS256 with the same
 * secret. The decoder checks signature, expiry and issuer; it accepts HS256 only.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public JwtEncoder jwtEncoder(JwtProperties proprietes) {
        SecretKey cle = JwtKeys.cle(proprietes.secret());
        return new NimbusJwtEncoder(new ImmutableSecret<>(cle));
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties proprietes) {
        SecretKey cle = JwtKeys.cle(proprietes.secret());
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(cle)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Default validators (expiry, not-before) plus the issuer check.
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenService.ISSUER));
        return decodeur;
    }
}
