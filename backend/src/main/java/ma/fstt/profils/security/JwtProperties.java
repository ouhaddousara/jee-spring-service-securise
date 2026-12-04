package ma.fstt.profils.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * JWT settings. The secret comes from the JWT_SECRET environment variable and is never versioned.
 *
 * @param secret            HMAC-SHA256 key material, at least 32 characters
 * @param expirationMinutes lifetime of an access token
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, @DefaultValue("30") long expirationMinutes) {
}
