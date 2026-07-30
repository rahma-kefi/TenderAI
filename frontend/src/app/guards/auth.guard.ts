import { Injectable } from '@angular/core';
import {
  ActivatedRouteSnapshot,
  CanActivate,
  Router,
  RouterStateSnapshot,
} from '@angular/router';
import { AuthService } from '../services/auth.service';

/**
 * Guard de route custom – ne dépend pas de keycloak-angular.
 * Vérifie le token JWT stocké en sessionStorage (géré par AuthService).
 * Redirige vers /login si l'utilisateur n'est pas authentifié.
 */
@Injectable({
  providedIn: 'root'
})
export class AuthGuard implements CanActivate {

  constructor(private authService: AuthService, private router: Router) {}

  canActivate(
    route: ActivatedRouteSnapshot,
    state: RouterStateSnapshot
  ): boolean {
    if (!this.authService.isAuthenticated()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: state.url } });
      return false;
    }

    // Vérification des rôles requis par la route (optionnel)
    const requiredRoles: string[] = route.data['roles'] ?? [];
    if (requiredRoles.length === 0) {
      return true; // Pas de rôles spécifiques = accès autorisé
    }

    const userRoles = this.authService.getRoles();
    const hasRole = requiredRoles.some(role => userRoles.includes(role));

    if (!hasRole) {
      this.router.navigate(['/']);
      return false;
    }

    return true;
  }
}
