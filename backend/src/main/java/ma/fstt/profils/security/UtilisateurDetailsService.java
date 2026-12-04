package ma.fstt.profils.security;

import java.util.LinkedHashSet;
import java.util.Set;
import ma.fstt.profils.domain.Droit;
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.domain.Utilisateur;
import ma.fstt.profils.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads an account for login. Each profile becomes a {@code ROLE_<NAME>} authority and each right
 * of that profile becomes an authority named after its code (e.g. {@code USER_WRITE}).
 */
@Service
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurs;

    @Autowired
    public UtilisateurDetailsService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurs.findWithProfilsByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));
        Set<GrantedAuthority> autorites = new LinkedHashSet<>();
        for (Profil profil : utilisateur.getProfils()) {
            autorites.add(new SimpleGrantedAuthority("ROLE_" + profil.getNom()));
            for (Droit droit : profil.getDroits()) {
                autorites.add(new SimpleGrantedAuthority(droit.getCode()));
            }
        }
        return User.withUsername(utilisateur.getUsername())
                .password(utilisateur.getMotDePasse())
                .authorities(autorites)
                .disabled(!utilisateur.isActif())
                .build();
    }
}
