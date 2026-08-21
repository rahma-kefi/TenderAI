import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/**
 * Layout vide pour les pages publiques (login, inscription).
 */
@Component({
  selector: 'app-auth-layout',
  standalone: true,
  // RouterOutlet est nécessaire pour que les routes enfants (login, inscription) s'affichent
  imports: [RouterOutlet],
  templateUrl: './auth-layout.component.html'
})
export class AuthLayoutComponent {}
