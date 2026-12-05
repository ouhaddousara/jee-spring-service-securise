<div align="center">

# Profils et droits

**API Spring orientée service, sécurisée par JWT, avec Jersey, GraphQL et un frontend Angular**

![Java 17](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Angular 22](https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white)
![MySQL 8](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Tests backend](https://img.shields.io/badge/tests%20backend-68%20passed-brightgreen)
![Auth](https://img.shields.io/badge/auth-JWT%20HS256-informational)

</div>

Application de gestion des **utilisateurs, profils et droits**, réalisée pour l'atelier 6 de Java EE (FST Tanger, cycle ingénieur LSI, Pr. Lotfi Elaachak). Elle sert de support pour étudier une question simple et centrale : *comment séparer proprement l'authentification de l'autorisation dans une application orientée service ?*

<p align="center">
  <img src="docs/rapport/figures/06-utilisateurs-admin.png" alt="Écran Utilisateurs vu par le compte admin" width="85%">
</p>

## Sommaire

1. [Ce que fait le projet](#1-ce-que-fait-le-projet)
2. [Architecture](#2-architecture)
3. [Décisions de conception](#3-décisions-de-conception)
4. [Démarrage rapide](#4-démarrage-rapide)
5. [Configuration](#5-configuration)
6. [Référence des API](#6-référence-des-api)
7. [Modèle de sécurité](#7-modèle-de-sécurité)
8. [Tests](#8-tests)
9. [Structure du dépôt](#9-structure-du-dépôt)
10. [Dépannage](#10-dépannage)
11. [Limites connues et pistes](#11-limites-connues-et-pistes)
12. [Conventions de contribution](#12-conventions-de-contribution)
13. [Rapport](#13-rapport)

## 1. Ce que fait le projet

- **Authentification** par formulaire ; un jeton JWT de 30 minutes est émis, sans session serveur.
- **Profils et droits** gérés par une API REST (Jersey).
- **Utilisateurs** gérés par une API GraphQL : création, modification, statut, affectation de profils, suppression.
- **Trois profils fournis** et **cinq droits** (voir ci-dessous) ; un administrateur peut composer de nouveaux profils.
- **Frontend Angular** dont les écrans suivent les droits du compte connecté.

| Droit | ADMIN | GESTIONNAIRE | LECTEUR |
|---|:-:|:-:|:-:|
| `USER_READ` | ✅ | ✅ | ✅ |
| `USER_WRITE` | ✅ | ✅ | |
| `PROFIL_READ` | ✅ | ✅ | ✅ |
| `PROFIL_WRITE` | ✅ | | |
| `DROIT_READ` | ✅ | ✅ | |

## 2. Architecture

```mermaid
flowchart LR
  A["Angular 22<br/>localhost:4200"] -- "REST /api (Jersey)" --> F
  A -- "GraphQL POST /graphql" --> F
  subgraph B["Spring Boot 4.2 - port 8082"]
    F["Filtres Spring Security<br/>JWT HS256, CORS, CSP"] --> C["Jersey + GraphQL"]
    C --> D["Services<br/>règles métier + @PreAuthorize"]
    D --> E["Repositories Spring Data JPA"]
  end
  E --> G[("MySQL 8<br/>migrations Flyway")]
```

Le domaine est un graphe N–N : **Utilisateur ⟷ Profil ⟷ Droit**. Un profil devient une autorité `ROLE_<NOM>` et chaque droit une autorité portant son code ; ces autorités voyagent dans le jeton.

Couches du backend (`ma.fstt.profils`) : `domain` (entités), `repository`, `service` (interfaces, implémentations, DTO, exceptions), `security`, `config`, `api` (Jersey), `graphql`.

## 3. Décisions de conception

Chaque ligne est détaillée, avec ses limites, dans le [rapport](#13-rapport).

| Sujet | Choix | Pourquoi |
|---|---|---|
| Authentification | JWT HS256, 30 min, pas de refresh token | Sans état : rien à synchroniser entre requêtes, et pas de session à régler avec le CORS |
| Stockage du jeton | Mémoire + `sessionStorage`, pas de cookie | Pas de cookie, donc pas de CSRF ; le risque XSS est assumé |
| CSRF | Désactivé volontairement | Le navigateur n'envoie aucun jeton de lui-même ; à revoir si le jeton passe en cookie |
| Autorisation | Règles d'URL **et** `@PreAuthorize` sur les services | Deux niveaux : une erreur dans l'un ne suffit pas à ouvrir un accès |
| Droits | Table N–N plutôt qu'énumération | Composer des profils sans toucher au code |
| Règles métier | Dans la couche service, pas dans l'interface | Un client qui contourne l'écran rencontre les mêmes règles |
| Schéma | Flyway + `ddl-auto=validate` | Schéma versionné ; Hibernate vérifie sans modifier |
| Jersey | Mode filtre ; ressources fournies par Spring ; JSON via le `JsonMapper` de Boot | Une seule version de Jackson ; Spring Security garde la main sur 401/403 |
| GraphQL | Introspection et GraphiQL coupés hors profil `dev` | Ne pas publier le schéma par défaut |
| Mots de passe | BCrypt coût 12, 12 à 64 caractères | Haché lent ; longueur plutôt que complexité imposée |

## 4. Démarrage rapide

### Prérequis

| Outil | Version |
|---|---|
| JDK | 17 |
| Maven | 3.9+ |
| MySQL | 8 |
| Node.js | 24.15+, ou 22.22.3+, ou 26 (exigence d'Angular 22) |
| Shell | PowerShell (Windows) |

### Étapes

```powershell
# 1. Base "profils" et utilisateur MySQL dédié (mots de passe saisis masqués)
.\scripts\creer-base.ps1

# 2. Compiler et lancer les tests du backend (aucune base requise)
cd backend; mvn clean verify; cd ..

# 3. Terminal 1 : l'API sur http://localhost:8082
.\scripts\lancer-backend.ps1

# 4. Terminal 2 : Angular sur http://localhost:4200
.\scripts\lancer-frontend.ps1
```

Les deux terminaux restent ouverts. Le script de l'API demande, en saisie masquée, le mot de passe MySQL, puis un mot de passe (12 caractères minimum) pour chacun des comptes de démonstration ; un champ vide ne crée pas le compte. Les identifiants vivent dans des variables d'environnement du processus, jamais dans un fichier. Avec `-Profil prod`, l'introspection GraphQL reste coupée.

### Comptes de démonstration

| Compte | Profil | Peut |
|---|---|---|
| `admin` | ADMIN | Tout, y compris attribuer des profils et supprimer des comptes |
| `gestionnaire` | GESTIONNAIRE | Gérer les utilisateurs sans attribuer de profil ; consulter profils et droits |
| `lecteur` | LECTEUR | Consulter utilisateurs et profils |

## 5. Configuration

Tout se règle par variables d'environnement ; `application.properties` ne contient que des références.

| Variable | Rôle | Défaut |
|---|---|---|
| `DB_NAME` | Nom de la base | `profils` |
| `DB_USER`, `DB_PASSWORD` | Compte MySQL de l'application | aucun (obligatoire) |
| `JWT_SECRET` | Clé de signature HS256, 32 octets minimum (contrôlé au démarrage) | aucun (obligatoire) |
| `CORS_ALLOWED_ORIGINS` | Origines autorisées, séparées par des virgules ; le joker est refusé | `http://localhost:4200` |
| `APP_ADMIN_PASSWORD`, `APP_GESTIONNAIRE_PASSWORD`, `APP_LECTEUR_PASSWORD` | Création des comptes de démonstration, seulement si renseignées | aucun |

Propriétés applicatives : `app.jwt.expiration-minutes` (30), `app.login.max-attempts` (5), `app.login.lock-minutes` (15). Profil Spring `dev` : active l'introspection GraphQL et les journaux de débogage de l'application.

## 6. Référence des API

### REST (Jersey), préfixe `/api`

| Méthode et chemin | Droit exigé | Rôle |
|---|---|---|
| `POST /api/auth/login` | aucun | Authentifie et renvoie un jeton |
| `GET /api/auth/me` | authentifié | Compte courant, profils, autorités |
| `GET /api/droits` | `DROIT_READ` | Liste des droits |
| `GET /api/profils`, `GET /api/profils/{id}` | `PROFIL_READ` | Lecture des profils |
| `POST`, `PUT`, `DELETE /api/profils` | `PROFIL_WRITE` | Écriture des profils |

Réponses d'erreur uniformes `{ "status", "message", "details" }`, jamais de trace : `400` requête invalide, `401` non authentifié, `403` droit manquant, `404` introuvable, `409` conflit ou règle métier, `429` trop de tentatives, `500` erreur interne générique.

### GraphQL, `POST /graphql` (authentifié)

| Opération | Droit (vérifié par `@PreAuthorize`) |
|---|---|
| `query utilisateurs`, `utilisateur(id)` | `USER_READ` |
| `mutation creerUtilisateur`, `modifierUtilisateur`, `definirStatutUtilisateur` | `USER_WRITE` |
| `mutation affecterProfils`, `supprimerUtilisateur` | rôle `ADMIN` |

Le type `Utilisateur` n'expose jamais de mot de passe. Une collection Postman est fournie dans `postman/`.

## 7. Modèle de sécurité

- **Aucun secret dans le dépôt** : ni mots de passe, ni clé JWT, ni jeton. La clé de signature est tirée au hasard à chaque lancement par le script ; redémarrer l'API invalide donc les jetons en cours.
- **Connexion** : message unique pour compte inconnu, mauvais mot de passe ou compte désactivé ; 5 échecs sur un même nom bloquent 15 minutes.
- **CORS** : méthodes `GET/POST/PUT/DELETE/OPTIONS`, en-têtes `Authorization`, `Content-Type`, `Accept`, sans identifiants.
- **En-têtes** : `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'` sur les réponses de l'API.
- **Élévation de privilèges** : un gestionnaire n'attribue pas de profil et n'agit pas sur un ADMIN ; personne ne se supprime, ne se désactive ni ne change ses propres profils ; le profil ADMIN est protégé.

> Aucun test d'intrusion ni audit externe n'a été mené. Ce dépôt décrit des mécanismes en place et testés, pas une garantie de sécurité.

## 8. Tests

| Cible | Commande | Dernier résultat relevé |
|---|---|---|
| Backend | `cd backend && mvn clean verify` | 68 tests, 0 échec, 0 erreur, `BUILD SUCCESS` |
| Frontend | `cd frontend && npx ng test --watch=false` | 21 tests (Vitest) |

Deux tests verrouillent des **contrats** plutôt que des comportements : l'un échoue si une méthode de service n'a pas d'annotation d'autorisation, l'autre si le schéma GraphQL expose un champ de mot de passe.

## 9. Structure du dépôt

```
backend/        Spring Boot 4.2 (pom.xml, src/main, src/test)
  src/main/java/ma/fstt/profils/
    domain/ repository/ service/ security/ config/ api/ graphql/
  src/main/resources/
    db/migration/  V1 (schéma), V2 (droits et profils de départ)
    graphql/       schema.graphqls
frontend/       Angular 22 (composants autonomes, signaux, Vitest)
scripts/        creer-base, lancer-backend, lancer-frontend (PowerShell)
postman/        collection de requêtes
docs/rapport/   rapport LaTeX (main.tex, chapitres/, figures/)
```

## 10. Dépannage

| Symptôme | Cause probable | Que faire |
|---|---|---|
| L'API ne démarre pas, message sur `JWT_SECRET` | Clé absente ou de moins de 32 octets | Lancer l'API par `lancer-backend.ps1`, qui en génère une |
| Échec au démarrage lié à la validation du schéma | Base absente ou schéma modifié à la main | Recréer la base avec `creer-base.ps1` ; Flyway rejoue les migrations |
| `401` après un redémarrage de l'API | La clé de signature change à chaque lancement | Se reconnecter |
| Erreur CORS dans le navigateur | Origine d'Angular absente de `CORS_ALLOWED_ORIGINS` | Ajouter l'origine exacte, sans joker |
| `429` à la connexion | 5 échecs consécutifs sur le même nom | Attendre 15 minutes ou redémarrer l'API |
| `npm` échoue avec `Class extends value undefined` | Installation de Node mélangée (ex. NVM + installateur) | Garder un seul gestionnaire Node ; réinstaller proprement |
| `ng` refuse de démarrer | Node trop ancien | Passer à 24.15+, 22.22.3+ ou 26 |

## 11. Limites connues et pistes

| Limite | Piste |
|---|---|
| Jeton dans `sessionStorage` (lisible en cas de XSS) | Cookie `HttpOnly` avec protection CSRF |
| Pas de révocation : un compte désactivé garde son jeton jusqu'à 30 minutes | Liste de révocation ou durée plus courte |
| Compteur d'échecs en mémoire | Stockage partagé (base, cache) |
| Clé HS256 partagée | Signature asymétrique (RS256, ES256) si plusieurs services vérifient |
| Pas de HTTPS en local ni de refresh token | TLS devant l'API ; refresh token avec rotation |
| « Mon compte » affiche `FACTOR_PASSWORD` et `FACTOR_BEARER` parmi les droits | Filtrer ces autorités (marqueurs de Spring Security 7, sans effet sur l'autorisation) |

## 12. Conventions de contribution

Commits en anglais, au format [Conventional Commits](https://www.conventionalcommits.org/), un par couche : `chore:`, `feat(domain):`, `feat(repository):`, `feat(service):`, `feat(security):`, `feat(api):`, `feat(graphql):`, `feat(frontend):`, `test:`, `docs:`, `docs(report):`. Avant tout commit, `git status --short` et une recherche de motifs de secrets (`password`, `secret`, `jwt`, `bearer`) : seuls des noms de variables doivent apparaître, jamais de valeur.

## 13. Rapport

Le rapport complet (conception, décisions, sécurité, tests, incidents, limites) est dans [`docs/rapport/rapport-atelier-6.pdf`](docs/rapport/rapport-atelier-6.pdf). Ses sources LaTeX : `docs/rapport/main.tex` et `docs/rapport/chapitres/`.

---

Sara Ouhaddou, cycle ingénieur LSI, FST Tanger · Encadrant : Pr. Lotfi Elaachak
