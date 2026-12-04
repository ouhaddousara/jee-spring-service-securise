import { Component, inject, OnInit, signal } from '@angular/core';
import { ApiService } from '../api.service';
import { messageErreur } from '../erreurs';
import { Droit } from '../models';

@Component({
  selector: 'app-droits',
  template: `
    <section class="carte">
      <h1>Droits</h1>
      <p class="aide">Catalogue des droits, en lecture seule : ils sont créés par les migrations.</p>
      @if (erreur()) {
        <p class="alerte erreur" role="alert">{{ erreur() }}</p>
      }
      <table>
        <thead>
          <tr><th>Code</th><th>Description</th></tr>
        </thead>
        <tbody>
          @for (d of droits(); track d.id) {
            <tr>
              <td><span class="pastille claire">{{ d.code }}</span></td>
              <td>{{ d.description }}</td>
            </tr>
          } @empty {
            <tr><td colspan="2"><em>Aucun droit</em></td></tr>
          }
        </tbody>
      </table>
    </section>
  `,
})
export class Droits implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly droits = signal<Droit[]>([]);
  protected readonly erreur = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      this.droits.set(await this.api.droits());
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }
}
