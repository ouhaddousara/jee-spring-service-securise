package ma.fstt.profils.security;

/** A freshly issued access token and its lifetime. */
public record JetonEmis(String valeur, long expireDansSecondes) {
}
