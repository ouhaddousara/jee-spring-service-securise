import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { messageErreur } from '../erreurs';
import { GraphqlService } from '../graphql.service';
import { Utilisateur } from '../models';

@Component({
  selector: 'app-utilisateurs',
  imports: [ReactiveFormsModule],
  template: `
    <section class="carte">
      <h1>Utilisateurs</h1>
      <p class="aide">Cet écran parle à l'API GraphQL (<code>/graphql</code>).</p>
      @if (erreur()) {
        <p class="alerte erreur" role="alert">{{ erreur() }}</p>
      }
      @if (info()) {
        <p class="alerte info">{{ info() }}</p>
      }
      <table>
        <thead>
          <tr>
            <th>Utilisateur</th><th>E-mail</th><th>Profils</th><th>Statut</th><th>Créé le</th>
            @if (peutEcrire()) {<th>Actions</th>}
          </tr>
        </thead>
        <tbody>
          @for (u of utilisateurs(); track u.id) {
            <tr [class.inactif]="!u.actif">
              <td>{{ u.username }} @if (u.username === auth.username()) {<em>(vous)</em>}</td>
              <td>{{ u.email }}</td>
              <td>
                @for (p of u.profils; track p) {
                  <span class="pastille">{{ p }}</span>
                } @empty {
                  <em>Aucun</em>
                }
              </td>
              <td>{{ u.actif ? 'Actif' : 'Désactivé' }}</td>
              <td>{{ u.dateCreation.substring(0, 10) }}</td>
              @if (peutEcrire()) {
                <td class="actions">
                  <button type="button" class="secondaire" (click)="choisir(u)">Gérer</button>
                </td>
              }
            </tr>
          } @empty {
            <tr><td [attr.colspan]="peutEcrire() ? 6 : 5"><em>Aucun utilisateur</em></td></tr>
          }
        </tbody>
      </table>
    </section>

    @if (selection(); as u) {
      <section class="carte">
        <h2>Gérer {{ u.username }}</h2>

        <form [formGroup]="formModification" (ngSubmit)="enregistrerModification()">
          <label for="m-email">Nouvelle adresse e-mail (laisser vide pour ne pas changer)</label>
          <input id="m-email" type="email" formControlName="email" />
          <label for="m-mdp">Nouveau mot de passe, 12 caractères minimum (laisser vide pour ne pas changer)</label>
          <input id="m-mdp" type="password" formControlName="motDePasse" autocomplete="new-password" />
          <div class="actions">
            <button type="submit" [disabled]="formModification.invalid">Enregistrer</button>
            <button type="button" class="secondaire" (click)="basculerStatut(u)">
              {{ u.actif ? 'Désactiver le compte' : 'Réactiver le compte' }}
            </button>
          </div>
        </form>

        @if (estAdmin()) {
          <fieldset>
            <legend>Profils (administrateur uniquement)</legend>
            @for (nom of profilsDisponibles(); track nom) {
              <label class="case">
                <input type="checkbox" [checked]="profilsChoisis().includes(nom)" (change)="basculer(profilsChoisis, nom, $event)" />
                {{ nom }}
              </label>
            }
            <div class="actions">
              <button type="button" (click)="enregistrerProfils(u)">Enregistrer les profils</button>
              <button type="button" class="danger" (click)="supprimer(u)">Supprimer le compte</button>
            </div>
          </fieldset>
        }
        <button type="button" class="secondaire" (click)="selection.set(null)">Fermer</button>
      </section>
    }

    @if (peutEcrire()) {
      <section class="carte">
        <h2>Nouvel utilisateur</h2>
        <form [formGroup]="formCreation" (ngSubmit)="creer()">
          <label for="c-username">Nom d'utilisateur</label>
          <input id="c-username" type="text" formControlName="username" autocomplete="off" />
          <label for="c-email">E-mail</label>
          <input id="c-email" type="email" formControlName="email" autocomplete="off" />
          <label for="c-mdp">Mot de passe (12 à 64 caractères)</label>
          <input id="c-mdp" type="password" formControlName="motDePasse" autocomplete="new-password" />
          <label class="case"><input type="checkbox" formControlName="actif" /> Compte actif</label>

          @if (estAdmin()) {
            <fieldset>
              <legend>Profils</legend>
              @for (nom of profilsDisponibles(); track nom) {
                <label class="case">
                  <input type="checkbox" [checked]="creationProfils().includes(nom)" (change)="basculer(creationProfils, nom, $event)" />
                  {{ nom }}
                </label>
              }
            </fieldset>
          } @else {
            <p class="aide">Seul un administrateur peut attribuer des profils : le compte sera créé sans profil.</p>
          }
          <button type="submit" [disabled]="formCreation.invalid">Créer l'utilisateur</button>
        </form>
      </section>
    }
  `,
})
export class Utilisateurs implements OnInit {
  private readonly graphql = inject(GraphqlService);
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly utilisateurs = signal<Utilisateur[]>([]);
  protected readonly profilsDisponibles = signal<string[]>([]);
  protected readonly selection = signal<Utilisateur | null>(null);
  protected readonly profilsChoisis = signal<string[]>([]);
  protected readonly creationProfils = signal<string[]>([]);
  protected readonly erreur = signal<string | null>(null);
  protected readonly info = signal<string | null>(null);

  protected readonly peutEcrire = computed(() => this.auth.hasAuthority('USER_WRITE'));
  protected readonly estAdmin = computed(() => this.auth.hasAuthority('ROLE_ADMIN'));

  protected readonly formCreation = this.fb.group({
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50), Validators.pattern(/^[A-Za-z0-9._-]+$/)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    motDePasse: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(64)]],
    actif: [true],
  });

  protected readonly formModification = this.fb.group({
    email: ['', [Validators.email, Validators.maxLength(150)]],
    motDePasse: ['', [Validators.minLength(12), Validators.maxLength(64)]],
  });

  async ngOnInit(): Promise<void> {
    await this.charger();
    if (this.estAdmin() && this.auth.hasAuthority('PROFIL_READ')) {
      try {
        this.profilsDisponibles.set((await this.api.profils()).map((p) => p.nom));
      } catch (e) {
        this.erreur.set(messageErreur(e));
      }
    }
  }

  protected basculer(cible: ReturnType<typeof signal<string[]>>, nom: string, evenement: Event): void {
    const coche = (evenement.target as HTMLInputElement).checked;
    cible.update((courants) => (coche ? [...courants.filter((n) => n !== nom), nom] : courants.filter((n) => n !== nom)));
  }

  protected choisir(utilisateur: Utilisateur): void {
    this.selection.set(utilisateur);
    this.profilsChoisis.set([...utilisateur.profils]);
    this.formModification.reset();
    this.info.set(null);
    this.erreur.set(null);
  }

  protected async creer(): Promise<void> {
    if (this.formCreation.invalid) {
      return;
    }
    const valeurs = this.formCreation.getRawValue();
    await this.executer(async () => {
      await this.graphql.creer({
        ...valeurs,
        profils: this.estAdmin() ? this.creationProfils() : [],
      });
      this.formCreation.reset({ username: '', email: '', motDePasse: '', actif: true });
      this.creationProfils.set([]);
      await this.charger();
    }, 'Utilisateur créé.');
  }

  protected async enregistrerModification(): Promise<void> {
    const u = this.selection();
    if (!u || this.formModification.invalid) {
      return;
    }
    const { email, motDePasse } = this.formModification.getRawValue();
    await this.executer(async () => {
      // An empty field means "unchanged": send null, never an empty string.
      await this.graphql.modifier(u.id, {
        email: email.trim() === '' ? null : email.trim(),
        motDePasse: motDePasse === '' ? null : motDePasse,
      });
      this.formModification.reset();
      await this.recharger(u.id);
    }, 'Modifications enregistrées.');
  }

  protected async basculerStatut(u: Utilisateur): Promise<void> {
    await this.executer(async () => {
      await this.graphql.definirStatut(u.id, !u.actif);
      await this.recharger(u.id);
    }, u.actif ? 'Compte désactivé.' : 'Compte réactivé.');
  }

  protected async enregistrerProfils(u: Utilisateur): Promise<void> {
    await this.executer(async () => {
      await this.graphql.affecterProfils(u.id, this.profilsChoisis());
      await this.recharger(u.id);
    }, 'Profils enregistrés.');
  }

  protected async supprimer(u: Utilisateur): Promise<void> {
    if (!window.confirm(`Supprimer définitivement le compte ${u.username} ?`)) {
      return;
    }
    await this.executer(async () => {
      await this.graphql.supprimer(u.id);
      this.selection.set(null);
      await this.charger();
    }, 'Compte supprimé.');
  }

  private async charger(): Promise<void> {
    try {
      this.utilisateurs.set(await this.graphql.utilisateurs());
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }

  /** Reloads the list and keeps the management panel on the same, refreshed user. */
  private async recharger(id: string): Promise<void> {
    await this.charger();
    const maj = this.utilisateurs().find((x) => x.id === id) ?? null;
    this.selection.set(maj);
    this.profilsChoisis.set(maj ? [...maj.profils] : []);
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
