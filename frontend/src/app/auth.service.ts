import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { API_URL } from './config';
import { LoginResponse } from './models';

interface Session {
  token: string;
  username: string;
  authorities: string[];
  /** Epoch milliseconds, read from the token's exp claim. */
  expiresAt: number;
}

const CLE_SESSION = 'profils.session';

/**
 * Holds the session. The token lives in memory and is mirrored in sessionStorage so a page reload
 * keeps the user connected. Known limit: a script injected into the page (XSS) could read it.
 * The Content-Security-Policy and Angular's template escaping are the defences; an HttpOnly cookie
 * would remove the risk but would bring CSRF back (see the report).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly session = signal<Session | null>(this.restaurer());

  readonly username = computed(() => this.session()?.username ?? null);
  readonly authorities = computed(() => this.session()?.authorities ?? []);
  readonly estConnecte = computed(() => this.session() !== null);

  login(username: string, password: string) {
    return this.http
      .post<LoginResponse>(`${API_URL}/api/auth/login`, { username, password })
      .pipe(tap((reponse) => this.demarrer(reponse)));
  }

  /** Returns the token while it is still valid; an expired session is dropped on the spot. */
  token(): string | null {
    const courante = this.session();
    if (courante === null) {
      return null;
    }
    if (Date.now() >= courante.expiresAt) {
      this.effacer();
      return null;
    }
    return courante.token;
  }

  sessionValide(): boolean {
    return this.token() !== null;
  }

  hasAuthority(autorite: string): boolean {
    return this.authorities().includes(autorite);
  }

  logout(): void {
    this.effacer();
    void this.router.navigate(['/login']);
  }

  /** Called when the server answers 401 to an authenticated request. */
  expirer(): void {
    this.effacer();
    void this.router.navigate(['/login'], { queryParams: { expire: 1 } });
  }

  private demarrer(reponse: LoginResponse): void {
    const expiration =
      this.lireExpiration(reponse.token) ?? Date.now() + reponse.expiresInSeconds * 1000;
    const nouvelle: Session = {
      token: reponse.token,
      username: reponse.username,
      authorities: reponse.authorities,
      expiresAt: expiration,
    };
    this.session.set(nouvelle);
    try {
      sessionStorage.setItem(CLE_SESSION, JSON.stringify(nouvelle));
    } catch {
      // Storage can be unavailable (private mode): the session then lives in memory only.
    }
  }

  private effacer(): void {
    this.session.set(null);
    try {
      sessionStorage.removeItem(CLE_SESSION);
    } catch {
      // nothing to clean
    }
  }

  private restaurer(): Session | null {
    try {
      const brut = sessionStorage.getItem(CLE_SESSION);
      if (!brut) {
        return null;
      }
      const lue = JSON.parse(brut) as Session;
      if (typeof lue.token !== 'string' || typeof lue.expiresAt !== 'number' || Date.now() >= lue.expiresAt) {
        sessionStorage.removeItem(CLE_SESSION);
        return null;
      }
      return lue;
    } catch {
      return null;
    }
  }

  /** Reads exp from the payload. This is display logic only: the server verifies the signature. */
  private lireExpiration(token: string): number | null {
    try {
      const charge = token.split('.')[1];
      const json = atob(charge.replace(/-/g, '+').replace(/_/g, '/'));
      const exp = (JSON.parse(json) as { exp?: number }).exp;
      return typeof exp === 'number' ? exp * 1000 : null;
    } catch {
      return null;
    }
  }
}
