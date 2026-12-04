export interface LoginResponse {
  token: string;
  type: string;
  expiresInSeconds: number;
  username: string;
  authorities: string[];
}

export interface Moi {
  username: string;
  email: string;
  profils: string[];
  authorities: string[];
}

/** GraphQL IDs are strings on the wire. */
export interface Utilisateur {
  id: string;
  username: string;
  email: string;
  actif: boolean;
  dateCreation: string;
  profils: string[];
}

export interface UtilisateurCreation {
  username: string;
  email: string;
  motDePasse: string;
  actif: boolean;
  profils: string[];
}

export interface UtilisateurModification {
  email: string | null;
  motDePasse: string | null;
}

export interface Profil {
  id: number;
  nom: string;
  description: string;
  droits: string[];
}

export interface ProfilSaisie {
  nom: string;
  description: string;
  droits: string[];
}

export interface Droit {
  id: number;
  code: string;
  description: string;
}
