package ma.fstt.profils.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues signed access tokens. The clock is injected so expiry can be tested without waiting. */
@Service
public class TokenService {

    // URL-shaped on purpose: Spring Security's issuer handling is defined for URL issuers.
    public static final String ISSUER = "https://profils-api.fstt.ma";
    public static final String CLAIM_AUTHORITIES = "authorities";

    private final JwtEncoder encodeur;
    private final JwtProperties proprietes;
    private final Clock horloge;

    @Autowired
    public TokenService(JwtEncoder encodeur, JwtProperties proprietes, Clock horloge) {
        this.encodeur = encodeur;
        this.proprietes = proprietes;
        this.horloge = horloge;
    }

    public JetonEmis emettre(Authentication authentication) {
        Instant maintenant = horloge.instant();
        Duration duree = Duration.ofMinutes(proprietes.expirationMinutes());
        List<String> autorites = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .sorted()
                .toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(authentication.getName())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(duree))
                .claim(CLAIM_AUTHORITIES, autorites)
                .build();
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        String valeur = encodeur.encode(JwtEncoderParameters.from(entete, claims)).getTokenValue();
        return new JetonEmis(valeur, duree.toSeconds());
    }
}
