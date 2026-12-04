package ma.fstt.profils.service.impl;

import java.util.List;
import java.util.Locale;
import ma.fstt.profils.domain.Profil;
import ma.fstt.profils.domain.Utilisateur;
import ma.fstt.profils.repository.UtilisateurRepository;
import ma.fstt.profils.security.JetonEmis;
import ma.fstt.profils.security.LoginAttemptService;
import ma.fstt.profils.security.TokenService;
import ma.fstt.profils.service.AuthService;
import ma.fstt.profils.service.ValidationSupport;
import ma.fstt.profils.service.dto.LoginRequest;
import ma.fstt.profils.service.dto.LoginResponse;
import ma.fstt.profils.service.dto.MoiDto;
import ma.fstt.profils.service.exception.IdentifiantsInvalidesException;
import ma.fstt.profils.service.exception.RessourceIntrouvableException;
import ma.fstt.profils.service.exception.TropDeTentativesException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokens;
    private final LoginAttemptService tentatives;
    private final UtilisateurRepository utilisateurs;
    private final ValidationSupport validation;

    @Autowired
    public AuthServiceImpl(AuthenticationManager authenticationManager, TokenService tokens,
                           LoginAttemptService tentatives, UtilisateurRepository utilisateurs,
                           ValidationSupport validation) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.tentatives = tentatives;
        this.utilisateurs = utilisateurs;
        this.validation = validation;
    }

    @Override
    public LoginResponse login(LoginRequest demande) {
        validation.valider(demande);
        String cle = demande.username().trim().toLowerCase(Locale.ROOT);
        if (tentatives.estBloque(cle)) {
            throw new TropDeTentativesException();
        }
        try {
            Authentication auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(cle, demande.password()));
            tentatives.reussite(cle);
            JetonEmis jeton = tokens.emettre(auth);
            return new LoginResponse(jeton.valeur(), "Bearer", jeton.expireDansSecondes(),
                    auth.getName(), noms(auth));
        } catch (AuthenticationException e) {
            // Unknown user, wrong password, disabled account: same answer, same counter.
            tentatives.echec(cle);
            throw new IdentifiantsInvalidesException();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public MoiDto moi() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Utilisateur utilisateur = utilisateurs.findWithProfilsByUsername(auth.getName())
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
        List<String> profils = utilisateur.getProfils().stream().map(Profil::getNom).sorted().toList();
        return new MoiDto(utilisateur.getUsername(), utilisateur.getEmail(), profils, noms(auth));
    }

    private static List<String> noms(Authentication auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).sorted().toList();
    }
}
