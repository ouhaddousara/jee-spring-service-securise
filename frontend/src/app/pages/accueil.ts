import { Component, inject, OnInit, signal } from '@angular/core';
import { ApiService } from '../api.service';
import { messageErreur } from '../erreurs';
import { Moi } from '../models';

@Component({
  selector: 'app-accueil',
  template: `
    <section class="carte">
      <h1>Mon compte</h1>
      @if (erreur()) {
        <p class="alerte erreur" role="alert">{{ erreur() }}</p>
      }
      @if (moi(); as m) {
        <dl>
          <dt>Nom d'utilisateur</dt>
          <dd>{{ m.username }}</dd>
          <dt>E-mail</dt>
          <dd>{{ m.email }}</dd>
          <dt>Profils</dt>
          <dd>
            @for (p of m.profils; track p) {
              <span class="pastille">{{ p }}</span>
            } @empty {
              <em>Aucun profil</em>
            }
          </dd>
          <dt>Droits effectifs</dt>
          <dd>
            @for (d of droits(m); track d) {
              <span class="pastille claire">{{ d }}</span>
            } @empty {
              <em>Aucun droit</em>
            }
          </dd>
        </dl>
      }
    </section>
  `,
})
export class Accueil implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly moi = signal<Moi | null>(null);
  protected readonly erreur = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      this.moi.set(await this.api.moi());
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }

  /** Authorities named ROLE_* are profiles, shown above; the rest are the rights. */
  protected droits(m: Moi): string[] {
    return m.authorities.filter((a) => !a.startsWith('ROLE_'));
  }
}
