import { HttpErrorResponse } from '@angular/common/http';

/** An error reported inside a GraphQL answer (HTTP status 200, "errors" array). */
export class GraphqlError extends Error {
  constructor(
    message: string,
    readonly classification?: string,
  ) {
    super(message);
    this.name = 'GraphqlError';
  }
}

/** Turns any failure into a short message that is safe and useful to show to the user. */
export function messageErreur(erreur: unknown): string {
  if (erreur instanceof GraphqlError) {
    return erreur.message;
  }
  if (erreur instanceof HttpErrorResponse) {
    const corps = erreur.error as { message?: unknown; details?: unknown } | null;
    const message = typeof corps?.message === 'string' ? corps.message : null;
    const details = Array.isArray(corps?.details) ? (corps.details as string[]) : [];
    switch (erreur.status) {
      case 0:
        return "Serveur injoignable : l'API est-elle démarrée sur le port 8082 ?";
      case 401:
        return message ?? 'Authentification requise';
      case 403:
        return 'Accès refusé : vous n’avez pas le droit nécessaire';
      case 429:
        return message ?? 'Trop de tentatives, réessayez plus tard';
      default:
        return details.length > 0 ? `${message ?? 'Requête invalide'} : ${details.join(' ; ')}` : (message ?? 'Erreur inattendue');
    }
  }
  return 'Erreur inattendue';
}
