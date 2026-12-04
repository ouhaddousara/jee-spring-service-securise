import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-acces-refuse',
  imports: [RouterLink],
  template: `
    <section class="carte etroite">
      <h1>Accès refusé</h1>
      <p>Votre compte n'a pas le droit nécessaire pour ouvrir cette page.</p>
      <a routerLink="/">Retour à mon compte</a>
    </section>
  `,
})
export class AccesRefuse {}
