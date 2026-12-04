package ma.fstt.profils.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * First level of authorization (URL rules) and stateless JWT authentication. The second level is
 * {@code @PreAuthorize} on the service interfaces.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource cors) throws Exception {
        http
                // No session and no cookie: the browser never sends credentials by itself, so there is
                // nothing for a cross-site request to ride on. CSRF protection is therefore switched off
                // on purpose. It must be re-enabled if the token ever moves into a cookie.
                .csrf(csrf -> csrf.disable())
                .cors(c -> c.configurationSource(cors))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/droits").hasAuthority("DROIT_READ")
                        .requestMatchers(HttpMethod.GET, "/api/profils", "/api/profils/*").hasAuthority("PROFIL_READ")
                        .requestMatchers(HttpMethod.POST, "/api/profils").hasAuthority("PROFIL_WRITE")
                        .requestMatchers(HttpMethod.PUT, "/api/profils/*").hasAuthority("PROFIL_WRITE")
                        .requestMatchers(HttpMethod.DELETE, "/api/profils/*").hasAuthority("PROFIL_WRITE")
                        // GraphQL: authentication here, fine-grained rights in the service layer.
                        .requestMatchers(HttpMethod.POST, "/graphql").authenticated()
                        // Everything else (including unknown paths) is closed.
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(convertisseur())))
                .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives("default-src 'none'; frame-ancestors 'none'")));
        return http.build();
    }

    /** Turns the "authorities" claim into Spring authorities as is (no automatic SCOPE_ prefix). */
    private JwtAuthenticationConverter convertisseur() {
        JwtGrantedAuthoritiesConverter autorites = new JwtGrantedAuthoritiesConverter();
        autorites.setAuthoritiesClaimName("authorities");
        autorites.setAuthorityPrefix("");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(autorites);
        return convertisseur;
    }
}
