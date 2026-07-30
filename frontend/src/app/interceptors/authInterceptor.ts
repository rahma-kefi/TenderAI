import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError } from 'rxjs/operators';
import { throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

/**
 * Intercepteur HTTP qui attache automatiquement le JWT (Bearer token)
 * à chaque requête sortante vers le Gateway.
 *
 * Intercepte également les erreurs 401 (Non autorisé) pour déconnecter 
 * l'utilisateur automatiquement si son token est expiré.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);

  // Ne pas ajouter le token pour les appels vers auth-service (login, refresh, logout)
  const isAuthRoute = req.url.includes('/auth/');
  const token = authService.getAccessToken();

  let modifiedReq = req;
  
  if (token && !isAuthRoute) {
    modifiedReq = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
  }

  return next(modifiedReq).pipe(
    catchError((error: HttpErrorResponse) => {
      // Si erreur 401 sur l'API (token expiré ou invalide), on déconnecte
      if (error.status === 401 && !isAuthRoute) {
        console.warn('[AuthInterceptor] Token invalide/expiré, déconnexion...');
        authService.logout();
      }
      return throwError(() => error);
    })
  );
};
