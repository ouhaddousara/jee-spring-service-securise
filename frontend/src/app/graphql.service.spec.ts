import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { API_URL } from './config';
import { GraphqlError, messageErreur } from './erreurs';
import { GraphqlService } from './graphql.service';

describe('GraphqlService', () => {
  let service: GraphqlService;
  let ctrl: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(GraphqlService);
    ctrl = TestBed.inject(HttpTestingController);
  });

  it('posts the query and returns the data', async () => {
    const promesse = service.utilisateurs();
    const req = ctrl.expectOne(`${API_URL}/graphql`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.query).toContain('utilisateurs');
    req.flush({ data: { utilisateurs: [{ id: '1', username: 'sara' }] } });
    expect(await promesse).toEqual([{ id: '1', username: 'sara' }]);
  });

  it('never asks for a password field', async () => {
    const promesse = service.utilisateurs();
    const req = ctrl.expectOne(`${API_URL}/graphql`);
    expect(req.request.body.query).not.toMatch(/mot_?de_?passe|password/i);
    req.flush({ data: { utilisateurs: [] } });
    await promesse;
  });

  it('turns a GraphQL error (HTTP 200) into a GraphqlError', async () => {
    const promesse = service.supprimer('3');
    ctrl.expectOne(`${API_URL}/graphql`).flush({
      errors: [{ message: 'Interdit', extensions: { classification: 'FORBIDDEN' } }],
    });
    await expect(promesse).rejects.toMatchObject({ message: 'Interdit', classification: 'FORBIDDEN' });
  });

  it('passes variables for a mutation', async () => {
    const promesse = service.definirStatut('2', false);
    const req = ctrl.expectOne(`${API_URL}/graphql`);
    expect(req.request.body.variables).toEqual({ id: '2', actif: false });
    req.flush({ data: { definirStatutUtilisateur: { id: '2', actif: false } } });
    expect((await promesse).actif).toBe(false);
  });
});

describe('messageErreur', () => {
  it('shows a GraphqlError message', () => {
    expect(messageErreur(new GraphqlError('Nom déjà utilisé'))).toBe('Nom déjà utilisé');
  });

  it('never leaks anything for an unknown error', () => {
    expect(messageErreur(new Error('stack secrète'))).toBe('Erreur inattendue');
  });
});
