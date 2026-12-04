import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="barre">
      <span class="marque">Profils <span class="et">&amp;</span> droits</span>
      @if (auth.estConnecte()) {
        <nav>
          <a routerLink="/" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: true }">Mon compte</a>
          @if (auth.hasAuthority('USER_READ')) {
            <a routerLink="/utilisateurs" routerLinkActive="actif">Utilisateurs</a>
          }
          @if (auth.hasAuthority('PROFIL_READ')) {
            <a routerLink="/profils" routerLinkActive="actif">Profils</a>
          }
          @if (auth.hasAuthority('DROIT_READ')) {
            <a routerLink="/droits" routerLinkActive="actif">Droits</a>
          }
        </nav>
        <span class="session">
          {{ auth.username() }}
          <button type="button" class="secondaire" (click)="auth.logout()">Déconnexion</button>
        </span>
      }
    </header>
    <main>
      <router-outlet />
    </main>
  `,
})
export class App {
  protected readonly auth = inject(AuthService);
}
