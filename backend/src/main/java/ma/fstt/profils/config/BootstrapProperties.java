package ma.fstt.profils.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Passwords of the initial accounts, read from environment variables (never from a file).
 * An account is created only when its password is provided.
 */
@ConfigurationProperties(prefix = "app.bootstrap")
public record BootstrapProperties(boolean enabled, String adminPassword, String gestionnairePassword,
                                  String lecteurPassword) {
}
