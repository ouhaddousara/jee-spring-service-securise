import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { messageErreur } from '../erreurs';
import { Droit, Profil } from '../models';

@Component({
  selector: 'app-profils',
  imports: [ReactiveFormsModule],
  template: `
    <section class="carte">
      <h1>Profils</h1>
      @if (erreur()) {
        <p class="alerte erreur" role="alert">{{ erreur() }}</p>
      }
      @if (info()) {
        <p class="alerte info">{{ info() }}</p>
      }
      <table>
        <thead>
          <tr><th>Profil</th><th>Description</th><th>Droits</th>@if (peutEcrire()) {<th>Actions</th>}</tr>
        </thead>
        <tbody>
          @for (p of profils(); track p.id) {
            <tr>
              <td><span class="pastille">{{ p.nom }}</span></td>
              <td>{{ p.description }}</td>
              <td>
                @for (d of p.droits; track d) {
                  <span class="pastille claire">{{ d }}</span>
                } @empty {
                  <em>Aucun</em>
                }
              </td>
              @if (peutEcrire()) {
                <td class="actions">
                  @if (p.nom === 'ADMIN') {
                    <em title="Le profil ADMIN est protégé">protégé</em>
                  } @else {
                    <button type="button" class="secondaire" (click)="editer(p)">Modifier</button>
                    <button type="button" class="danger" (click)="supprimer(p)">Supprimer</button>
                  }
                </td>
              }
            </tr>
          } @empty {
            <tr><td [attr.colspan]="peutEcrire() ? 4 : 3"><em>Aucun profil</em></td></tr>
          }
        </tbody>
      </table>
    </section>

    @if (peutEcrire()) {
      <section class="carte">
        <h2>{{ enEdition() ? 'Modifier le profil ' + enEdition()!.nom : 'Nouveau profil' }}</h2>
        <form [formGroup]="formulaire" (ngSubmit)="enregistrer()">
          <label for="nom">Nom (majuscules, chiffres, tiret bas)</label>
          <input id="nom" type="text" formControlName="nom" />
          @if (formulaire.controls.nom.touched && formulaire.controls.nom.invalid) {
            <small class="champ-erreur">2 à 50 caractères : majuscules, chiffres et tiret bas, en commençant par une lettre.</small>
          }

          <label for="description">Description</label>
          <input id="description" type="text" formControlName="description" />

          <fieldset>
            <legend>Droits accordés</legend>
            @for (d of droitsDisponibles(); track d.id) {
              <label class="case">
                <input type="checkbox" [checked]="droitsChoisis().includes(d.code)" (change)="basculerDroit(d.code, $event)" />
                <span class="pastille claire">{{ d.code }}</span> {{ d.description }}
              </label>
            }
          </fieldset>

          <div class="actions">
            <button type="submit" [disabled]="formulaire.invalid">{{ enEdition() ? 'Enregistrer' : 'Créer' }}</button>
            @if (enEdition()) {
              <button type="button" class="secondaire" (click)="annuler()">Annuler</button>
            }
          </div>
        </form>
      </section>
    }
  `,
})
export class Profils implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  protected readonly profils = signal<Profil[]>([]);
  protected readonly droitsDisponibles = signal<Droit[]>([]);
  protected readonly droitsChoisis = signal<string[]>([]);
  protected readonly enEdition = signal<Profil | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly info = signal<string | null>(null);
  protected readonly peutEcrire = computed(() => this.auth.hasAuthority('PROFIL_WRITE'));

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    nom: ['', [Validators.required, Validators.pattern(/^[A-Z][A-Z0-9_]{1,49}$/)]],
    description: ['', [Validators.required, Validators.maxLength(255)]],
  });

  async ngOnInit(): Promise<void> {
    await this.charger();
    if (this.peutEcrire() && this.auth.hasAuthority('DROIT_READ')) {
      try {
        this.droitsDisponibles.set(await this.api.droits());
      } catch (e) {
        this.erreur.set(messageErreur(e));
      }
    }
  }

  protected basculerDroit(code: string, evenement: Event): void {
    const coche = (evenement.target as HTMLInputElement).checked;
    this.droitsChoisis.update((courants) =>
      coche ? [...courants.filter((c) => c !== code), code] : courants.filter((c) => c !== code),
    );
  }

  protected editer(profil: Profil): void {
    this.enEdition.set(profil);
    this.formulaire.setValue({ nom: profil.nom, description: profil.description });
    this.droitsChoisis.set([...profil.droits]);
    this.info.set(null);
    this.erreur.set(null);
  }

  protected annuler(): void {
    this.enEdition.set(null);
    this.formulaire.reset();
    this.droitsChoisis.set([]);
  }

  protected async enregistrer(): Promise<void> {
    if (this.formulaire.invalid) {
      return;
    }
    const saisie = { ...this.formulaire.getRawValue(), droits: this.droitsChoisis() };
    const edition = this.enEdition();
    await this.executer(async () => {
      if (edition) {
        await this.api.modifierProfil(edition.id, saisie);
      } else {
        await this.api.creerProfil(saisie);
      }
      this.annuler();
      await this.charger();
    }, edition ? 'Profil modifié.' : 'Profil créé.');
  }

  protected async supprimer(profil: Profil): Promise<void> {
    if (!window.confirm(`Supprimer le profil ${profil.nom} ?`)) {
      return;
    }
    await this.executer(async () => {
      await this.api.supprimerProfil(profil.id);
      await this.charger();
    }, 'Profil supprimé.');
  }

  private async charger(): Promise<void> {
    try {
      this.profils.set(await this.api.profils());
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }

  private async executer(action: () => Promise<void>, message: string): Promise<void> {
    this.erreur.set(null);
    this.info.set(null);
    try {
      await action();
      this.info.set(message);
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }
}
