import { Component, OnInit, OnDestroy } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ButtonModule } from 'primeng/button';
//On importe le NavbarComponent
import { NavbarComponent } from './navbar.component';
import { AuthService } from './services/auth.service';

// Intervalle de refresh : toutes les 4 minutes (access_token expire en 5 min par défaut)
const REFRESH_INTERVAL_MS = 4 * 60 * 1000;

@Component({
  selector: 'app-root',  //c'est le 1er composant qui se charge au demarrage de l'app
  standalone: true,
  //On ajoute NavbarComponent dans la liste des imports pour que <app-navbar> fonctionne
  imports: [RouterOutlet, ButtonModule, NavbarComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})

//Pour que la session ne se coupe pas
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
