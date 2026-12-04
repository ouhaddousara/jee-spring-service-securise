import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, UrlTree } from '@angular/router';
import { ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { AuthService } from './auth.service';
import { authGuard, droitGuard } from './guards';

describe('guards', () => {
  const auth = { sessionValide: vi.fn(), hasAuthority: vi.fn() };
  const route = {} as ActivatedRouteSnapshot;
  const etat = {} as RouterStateSnapshot;

  beforeEach(() => {
    auth.sessionValide.mockReset();
    auth.hasAuthority.mockReset();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
  });

  const url = (r: unknown) => TestBed.inject(Router).serializeUrl(r as UrlTree);

  it('authGuard lets a connected user in', () => {
    auth.sessionValide.mockReturnValue(true);
    expect(TestBed.runInInjectionContext(() => authGuard(route, etat))).toBe(true);
  });

  it('authGuard redirects an anonymous user to /login', () => {
    auth.sessionValide.mockReturnValue(false);
    expect(url(TestBed.runInInjectionContext(() => authGuard(route, etat)))).toBe('/login');
  });

  it('droitGuard lets in a user holding the authority', () => {
    auth.sessionValide.mockReturnValue(true);
    auth.hasAuthority.mockReturnValue(true);
    expect(TestBed.runInInjectionContext(() => droitGuard('USER_READ')(route, etat))).toBe(true);
    expect(auth.hasAuthority).toHaveBeenCalledWith('USER_READ');
  });

  it('droitGuard sends a user without the authority to /acces-refuse', () => {
    auth.sessionValide.mockReturnValue(true);
    auth.hasAuthority.mockReturnValue(false);
    expect(url(TestBed.runInInjectionContext(() => droitGuard('USER_READ')(route, etat)))).toBe('/acces-refuse');
  });

  it('droitGuard sends an anonymous user to /login', () => {
    auth.sessionValide.mockReturnValue(false);
    expect(url(TestBed.runInInjectionContext(() => droitGuard('USER_READ')(route, etat)))).toBe('/login');
  });
});
