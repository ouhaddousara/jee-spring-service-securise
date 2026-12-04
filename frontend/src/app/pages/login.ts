import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../auth.service';
import { messageErreur } from '../erreurs';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  template: `
    <section class="carte etroite">
      <h1>Connexion</h1>
      @if (expire) {
        <p class="alerte info">Votre session a expiré, reconnectez-vous.</p>
      }
      @if (erreur()) {
        <p class="alerte erreur" role="alert">{{ erreur() }}</p>
      }
      <form [formGroup]="formulaire" (ngSubmit)="connecter()">
        <label for="username">Nom d'utilisateur</label>
        <input id="username" type="text" formControlName="username" autocomplete="username" />

        <label for="password">Mot de passe</label>
        <input id="password" type="password" formControlName="password" autocomplete="current-password" />

        <button type="submit" [disabled]="formulaire.invalid || chargement()">
          {{ chargement() ? 'Connexion…' : 'Se connecter' }}
        </button>
      </form>
    </section>
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly expire = inject(ActivatedRoute).snapshot.queryParamMap.has('expire');

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    username: ['', [Validators.required, Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.maxLength(128)]],
  });
  protected readonly erreur = signal<string | null>(null);
  protected readonly chargement = signal(false);

  protected async connecter(): Promise<void> {
    if (this.formulaire.invalid) {
      return;
    }
    this.chargement.set(true);
    this.erreur.set(null);
    try {
      const { username, password } = this.formulaire.getRawValue();
      await firstValueFrom(this.auth.login(username, password));
      this.formulaire.reset();
      await this.router.navigate(['/']);
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.chargement.set(false);
    }
  }
}
