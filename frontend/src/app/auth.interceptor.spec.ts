import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { API_URL } from './config';

describe('authInterceptor', () => {
  let http: HttpClient;
  let ctrl: HttpTestingController;
  const auth = { token: vi.fn(), expirer: vi.fn() };

  beforeEach(() => {
    auth.token.mockReset();
    auth.expirer.mockReset();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AuthService, useValue: auth },
      ],
    });
    http = TestBed.inject(HttpClient);
    ctrl = TestBed.inject(HttpTestingController);
  });

  it('adds the Bearer token to calls to our API', () => {
    auth.token.mockReturnValue('jeton-de-test');
    http.get(`${API_URL}/api/droits`).subscribe();
    const req = ctrl.expectOne(`${API_URL}/api/droits`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer jeton-de-test');
    req.flush([]);
  });

  it('never sends the token to another origin', () => {
    auth.token.mockReturnValue('jeton-de-test');
    http.get('https://exemple.org/donnees').subscribe();
    const req = ctrl.expectOne('https://exemple.org/donnees');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('sends no header when there is no session', () => {
    auth.token.mockReturnValue(null);
    http.get(`${API_URL}/api/droits`).subscribe();
    const req = ctrl.expectOne(`${API_URL}/api/droits`);
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  it('ends the session on a 401', () => {
    auth.token.mockReturnValue('x');
    http.get(`${API_URL}/api/droits`).subscribe({ error: () => undefined });
    ctrl.expectOne(`${API_URL}/api/droits`).flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(auth.expirer).toHaveBeenCalledTimes(1);
  });

  it('does not end the session when the login itself answers 401', () => {
    auth.token.mockReturnValue(null);
    http.post(`${API_URL}/api/auth/login`, {}).subscribe({ error: () => undefined });
    ctrl.expectOne(`${API_URL}/api/auth/login`).flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(auth.expirer).not.toHaveBeenCalled();
  });
});
