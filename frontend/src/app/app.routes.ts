import { Routes } from '@angular/router';
import { authGuard, droitGuard } from './guards';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login').then((m) => m.Login), title: 'Connexion' },
  {
    path: '',
    pathMatch: 'full',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/accueil').then((m) => m.Accueil),
    title: 'Mon compte',
  },
  {
    path: 'utilisateurs',
    canActivate: [droitGuard('USER_READ')],
    loadComponent: () => import('./pages/utilisateurs').then((m) => m.Utilisateurs),
    title: 'Utilisateurs',
  },
  {
    path: 'profils',
    canActivate: [droitGuard('PROFIL_READ')],
    loadComponent: () => import('./pages/profils').then((m) => m.Profils),
    title: 'Profils',
  },
  {
    path: 'droits',
    canActivate: [droitGuard('DROIT_READ')],
    loadComponent: () => import('./pages/droits').then((m) => m.Droits),
    title: 'Droits',
  },
  {
    path: 'acces-refuse',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/acces-refuse').then((m) => m.AccesRefuse),
    title: 'Accès refusé',
  },
  { path: '**', redirectTo: '' },
];
