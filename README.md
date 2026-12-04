# Profils et droits – application Spring orientée service, sécurisée

Atelier 6 (FST Tanger, LSI 2e année) : gestion d'utilisateurs, de profils et de droits, derrière une API sécurisée par JWT.

## Architecture

```mermaid
flowchart LR
  A[Angular 22<br/>localhost:4200] -- "REST /api (Jersey)" --> B
  A -- "GraphQL /graphql" --> B
  subgraph B[Spring Boot 4 - port 8082]
    S[Spring Security<br/>JWT HS256] --> C[Jersey + GraphQL]
    C --> D[Services @PreAuthorize]
    D --> E[Repositories JPA]
  end
  E --> F[(MySQL 8<br/>Flyway)]
```

- **Jersey** : authentification, profils, droits. **GraphQL** : gestion des utilisateurs.
- **Modèle** : Utilisateur N–N Profil N–N Droit. Profils fournis : `ADMIN`, `GESTIONNAIRE`, `LECTEUR`.
- **Autorisation à deux niveaux** : règles d'URL dans `SecurityFilterChain` et `@PreAuthorize` sur les interfaces de service.

## Décisions de sécurité

- JWT HS256, 30 minutes, sans refresh token ; clé fournie par `JWT_SECRET` (32 caractères minimum).
- Mots de passe hachés en BCrypt (coût 12) ; erreurs de connexion génériques ; blocage après 5 échecs (15 min, en mémoire).
- CORS : origines explicites uniquement (`http://localhost:4200` par défaut), jamais de joker.
- CSRF désactivé volontairement : pas de cookie, le jeton est envoyé dans l'en-tête `Authorization`.
- Introspection GraphQL active uniquement avec le profil `dev`.
- Règles anti-élévation de privilèges dans la couche service (un gestionnaire ne peut pas attribuer de profil, ni agir sur un ADMIN).

**Limites assumées** : le jeton est gardé dans `sessionStorage` (exposé en cas de XSS) ; un compte désactivé garde un jeton valide jusqu'à son expiration ; le blocage des tentatives n'est pas partagé entre instances.

## Prérequis

JDK 17, Maven 3.9, MySQL 8, Node ≥ 24.15 (ou 22.22.3+), npm.

## Démarrage (PowerShell)

```powershell
.\scripts\creer-base.ps1      # base 'profils' + utilisateur dédié (mots de passe saisis masqués)
cd backend; mvn clean verify; cd ..
.\scripts\lancer-backend.ps1  # terminal 1 : API sur http://localhost:8082
.\scripts\lancer-frontend.ps1 # terminal 2 : Angular sur http://localhost:4200
```

Aucun secret n'est versionné : `application.properties` ne contient que des références (`${DB_PASSWORD}`, `${JWT_SECRET}`). Les comptes de démonstration ne sont créés que si `APP_ADMIN_PASSWORD`, `APP_GESTIONNAIRE_PASSWORD`, `APP_LECTEUR_PASSWORD` sont définies.

## Tests

`mvn clean verify` (backend, sans MySQL) et `npx ng test --watch=false` dans `frontend/` (Vitest).

## Structure

```
backend/   Spring Boot (domain, repository, service, security, api, graphql)
frontend/  Angular
scripts/   scripts PowerShell
postman/   collection de requêtes
```
