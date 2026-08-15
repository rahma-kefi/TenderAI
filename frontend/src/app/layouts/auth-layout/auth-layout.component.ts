import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/**
 * Layout vide pour les pages publiques (login, inscription).
 * Ce layout ne contient que <router-outlet> : aucune navbar n'est affichée.
 * Toute route déclarée sous ce layout est donc rendue sans barre de navigation.
 */
@Component({
  selector: 'app-auth-layout',
  standalone: true,
  // RouterOutlet est nécessaire pour que les routes enfants (login, inscription) s'affichent
  imports: [RouterOutlet],
  templateUrl: './auth-layout.component.html'
})
export class AuthLayoutComponent {}
