import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { API_URL } from './config';

/** Builds an unsigned, fake token: only the exp claim matters to the client. */
function fauxJeton(expEnSecondes: number): string {
  const charge = btoa(JSON.stringify({ exp: expEnSecondes })).replace(/=+$/, '');
  return `entete.${charge}.signature`;
}

describe('AuthService', () => {
  function creer(): { auth: AuthService; http: HttpTestingController } {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    return { auth: TestBed.inject(AuthService), http: TestBed.inject(HttpTestingController) };
  }

  beforeEach(() => sessionStorage.clear());

  it('starts disconnected', () => {
    const { auth } = creer();
    expect(auth.estConnecte()).toBe(false);
    expect(auth.token()).toBeNull();
  });

  it('stores the session after a successful login', () => {
    const { auth, http } = creer();
    const jeton = fauxJeton(Math.floor(Date.now() / 1000) + 1800);
    auth.login('sara', 'x').subscribe();
    const req = http.expectOne(`${API_URL}/api/auth/login`);
    expect(req.request.method).toBe('POST');
    req.flush({ token: jeton, username: 'sara', authorities: ['ROLE_ADMIN', 'USER_READ'], expiresInSeconds: 1800 });

    expect(auth.estConnecte()).toBe(true);
    expect(auth.token()).toBe(jeton);
    expect(auth.hasAuthority('USER_READ')).toBe(true);
    expect(auth.hasAuthority('USER_WRITE')).toBe(false);
  });

  it('drops an expired token on the spot', () => {
    const { auth, http } = creer();
    auth.login('sara', 'x').subscribe();
    http.expectOne(`${API_URL}/api/auth/login`).flush({
      token: fauxJeton(Math.floor(Date.now() / 1000) - 10),
      username: 'sara',
      authorities: [],
      expiresInSeconds: 1800,
    });
    expect(auth.token()).toBeNull();
    expect(auth.estConnecte()).toBe(false);
  });

  it('logout clears the session and goes to the login page', () => {
    const { auth, http } = creer();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    auth.login('sara', 'x').subscribe();
    http.expectOne(`${API_URL}/api/auth/login`).flush({
      token: fauxJeton(Math.floor(Date.now() / 1000) + 600),
      username: 'sara',
      authorities: [],
      expiresInSeconds: 600,
    });
    auth.logout();
    expect(auth.estConnecte()).toBe(false);
    expect(sessionStorage.getItem('profils.session')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('restores a valid session from sessionStorage and ignores a corrupted one', () => {
    sessionStorage.setItem(
      'profils.session',
      JSON.stringify({ token: 'a.b.c', username: 'x', authorities: ['USER_READ'], expiresAt: Date.now() + 60_000 }),
    );
    expect(creer().auth.username()).toBe('x');

    TestBed.resetTestingModule();
    sessionStorage.setItem('profils.session', '{not json');
    expect(creer().auth.estConnecte()).toBe(false);
  });
});
