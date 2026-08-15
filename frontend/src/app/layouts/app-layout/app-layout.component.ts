import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from '../../pages/shared/navbar.component';

/**
 * Layout principal pour les pages protégées (accueil, AO, admin…).
 * Ce layout intègre la <app-navbar> en en-tête, puis le <router-outlet> pour le contenu.
 * Toute route déclarée sous ce layout bénéficie automatiquement de la barre de navigation,
 * sans avoir à utiliser *ngIf ni à dupliquer le composant navbar dans chaque page.
 */
@Component({
  selector: 'app-app-layout',
  standalone: true,
  // NavbarComponent est importé ici une seule fois pour tout le groupe de routes
  imports: [RouterOutlet, NavbarComponent],
  templateUrl: './app-layout.component.html'
})
export class AppLayoutComponent {}
