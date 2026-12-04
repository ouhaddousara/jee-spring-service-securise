import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { API_URL } from './config';
import { GraphqlError } from './erreurs';
import { Utilisateur, UtilisateurCreation, UtilisateurModification } from './models';

interface GraphqlReponse<T> {
  data?: T;
  errors?: { message: string; extensions?: { classification?: string } }[];
}

const CHAMPS = 'id username email actif dateCreation profils';

/**
 * Minimal GraphQL client: one POST per operation. GraphQL reports business errors with HTTP 200,
 * so the "errors" array is checked here; transport errors (401, 403, network) stay HttpErrorResponse.
 */
@Injectable({ providedIn: 'root' })
export class GraphqlService {
  private readonly http = inject(HttpClient);

  async executer<T>(query: string, variables: Record<string, unknown> = {}): Promise<T> {
    const reponse = await firstValueFrom(
      this.http.post<GraphqlReponse<T>>(`${API_URL}/graphql`, { query, variables }),
    );
    if (reponse.errors && reponse.errors.length > 0) {
      const premiere = reponse.errors[0];
      throw new GraphqlError(premiere.message, premiere.extensions?.classification);
    }
    return reponse.data as T;
  }

  async utilisateurs(): Promise<Utilisateur[]> {
    const r = await this.executer<{ utilisateurs: Utilisateur[] }>(`query { utilisateurs { ${CHAMPS} } }`);
    return r.utilisateurs;
  }

  async creer(input: UtilisateurCreation): Promise<Utilisateur> {
    const r = await this.executer<{ creerUtilisateur: Utilisateur }>(
      `mutation($input: UtilisateurCreation!) { creerUtilisateur(input: $input) { ${CHAMPS} } }`,
      { input },
    );
    return r.creerUtilisateur;
  }

  async modifier(id: string, input: UtilisateurModification): Promise<Utilisateur> {
    const r = await this.executer<{ modifierUtilisateur: Utilisateur }>(
      `mutation($id: ID!, $input: UtilisateurModification!) { modifierUtilisateur(id: $id, input: $input) { ${CHAMPS} } }`,
      { id, input },
    );
    return r.modifierUtilisateur;
  }

  async definirStatut(id: string, actif: boolean): Promise<Utilisateur> {
    const r = await this.executer<{ definirStatutUtilisateur: Utilisateur }>(
      `mutation($id: ID!, $actif: Boolean!) { definirStatutUtilisateur(id: $id, actif: $actif) { ${CHAMPS} } }`,
      { id, actif },
    );
    return r.definirStatutUtilisateur;
  }

  async affecterProfils(id: string, profils: string[]): Promise<Utilisateur> {
    const r = await this.executer<{ affecterProfils: Utilisateur }>(
      `mutation($id: ID!, $profils: [String!]!) { affecterProfils(id: $id, profils: $profils) { ${CHAMPS} } }`,
      { id, profils },
    );
    return r.affecterProfils;
  }

  async supprimer(id: string): Promise<void> {
    await this.executer<{ supprimerUtilisateur: boolean }>(
      `mutation($id: ID!) { supprimerUtilisateur(id: $id) }`,
      { id },
    );
  }
}
