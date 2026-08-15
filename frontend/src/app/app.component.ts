import { Component, OnInit, OnDestroy } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AuthService } from './services/auth.service';

/**
 * AppComponent — Composant racine de l'application.
 *
 * Depuis la restructuration en layouts, ce composant ne contient plus <app-navbar>.
 * La navbar est désormais gérée par AppLayoutComponent, qui est chargé uniquement
 * pour les routes protégées. Les routes publiques (login, inscription) utilisent
 * AuthLayoutComponent, qui ne contient que <router-outlet>.
 *
 * Ce composant reste responsable du refresh périodique du token JWT.
 */

// Intervalle de refresh : toutes les 4 minutes (access_token expire en 5 min par défaut)
const REFRESH_INTERVAL_MS = 4 * 60 * 1000;

@Component({
  selector: 'app-root',  // c'est le 1er composant qui se charge au démarrage de l'app
  standalone: true,
  // NavbarComponent n'est plus importé ici : il appartient à AppLayoutComponent
  imports: [RouterOutlet, ButtonModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})

// Pour que la session ne se coupe pas
export class AppComponent implements OnInit, OnDestroy {
  title = 'frontend';
  private refreshIntervalId?: ReturnType<typeof setInterval>;

  constructor(private authService: AuthService) {}

  ngOnInit(): void {
    // Lance le refresh périodique uniquement si l'utilisateur est connecté
    this.startTokenRefresh();
  }

  ngOnDestroy(): void {
    // Nettoie l'intervalle pour éviter les fuites mémoire
    if (this.refreshIntervalId) {
      clearInterval(this.refreshIntervalId);
    }
  }

  private startTokenRefresh(): void {
    this.refreshIntervalId = setInterval(() => {
      if (this.authService.isAuthenticated()) {
        this.authService.refreshToken().subscribe({
          next: () => console.log('[AppComponent] Token rafraîchi avec succès.'),
          error: () => {} // AuthService gère déjà la déconnexion en cas d'échec
        });
      }
    }, REFRESH_INTERVAL_MS);
  }
}
