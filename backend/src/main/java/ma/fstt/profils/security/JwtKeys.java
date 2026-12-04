package ma.fstt.profils.security;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/** Builds the HMAC key and fails fast when the secret is missing or too short to be safe. */
public final class JwtKeys {

    /** HS256 needs at least 256 bits of key material. */
    public static final int TAILLE_MIN_OCTETS = 32;

    private JwtKeys() {
    }

    public static SecretKey cle(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET est absent : démarrez avec scripts/lancer-backend.ps1");
        }
        byte[] octets = secret.getBytes(StandardCharsets.UTF_8);
        if (octets.length < TAILLE_MIN_OCTETS) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins " + TAILLE_MIN_OCTETS + " caractères");
        }
        return new SecretKeySpec(octets, "HmacSHA256");
    }
}
