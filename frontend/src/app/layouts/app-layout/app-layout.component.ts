import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from '../../pages/shared/navbar.component';

/**
 * Layout principal pour les pages protégées (accueil, AO, admin…).
 */
@Component({
  selector: 'app-app-layout',
  standalone: true,
  // NavbarComponent est importé ici une seule fois pour tout le groupe de routes
  imports: [RouterOutlet, NavbarComponent],
  templateUrl: './app-layout.component.html'
})
export class AppLayoutComponent {}
