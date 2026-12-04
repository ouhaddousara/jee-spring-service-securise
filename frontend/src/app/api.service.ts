import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { API_URL } from './config';
import { Droit, Moi, Profil, ProfilSaisie } from './models';

/** Calls to the Jersey REST API (everything except user management, which is GraphQL). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API_URL}/api`;

  moi(): Promise<Moi> {
    return firstValueFrom(this.http.get<Moi>(`${this.base}/auth/me`));
  }

  droits(): Promise<Droit[]> {
    return firstValueFrom(this.http.get<Droit[]>(`${this.base}/droits`));
  }

  profils(): Promise<Profil[]> {
    return firstValueFrom(this.http.get<Profil[]>(`${this.base}/profils`));
  }

  creerProfil(saisie: ProfilSaisie): Promise<Profil> {
    return firstValueFrom(this.http.post<Profil>(`${this.base}/profils`, saisie));
  }

  modifierProfil(id: number, saisie: ProfilSaisie): Promise<Profil> {
    return firstValueFrom(this.http.put<Profil>(`${this.base}/profils/${id}`, saisie));
  }

  async supprimerProfil(id: number): Promise<void> {
    await firstValueFrom(this.http.delete<void>(`${this.base}/profils/${id}`));
  }
}
