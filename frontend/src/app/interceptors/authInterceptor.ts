import { HttpInterceptorFn, HttpErrorResponse, HttpRequest, HttpHandlerFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap } from 'rxjs/operators';
import { throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

/**
 * Intercepteur HTTP qui attache automatiquement le JWT (Bearer token)
 * à chaque requête sortante vers le Gateway.
 *
 * En cas d'erreur 401 (token expiré), tente d'abord un refresh silencieux
 * avant de déconnecter l'utilisateur.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);

  // Ne pas ajouter le token pour les appels vers auth-service (login, refresh, logout)
  const isAuthRoute = req.url.includes('/auth/');
  const token = authService.getAccessToken();

  const modifiedReq = (token && !isAuthRoute)
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(modifiedReq).pipe(
    catchError((error: HttpErrorResponse) => {
      // Si erreur 401 sur une route protégée, on tente un refresh silencieux
      if (error.status === 401 && !isAuthRoute) {
        console.warn('[AuthInterceptor] Token expiré, tentative de refresh...');
        return authService.refreshToken().pipe(
          switchMap((res) => {
            // Rejouer la requête originale avec le nouveau token
            const retryReq = req.clone({
              setHeaders: { Authorization: `Bearer ${res.accessToken}` }
            });
            return next(retryReq);
          }),
          catchError((refreshError) => {
            // Le refresh a échoué : AuthService a déjà appelé logout()
            console.error('[AuthInterceptor] Refresh échoué, déconnexion.');
            return throwError(() => refreshError);
          })
        );
      }
      return throwError(() => error);
    })
  );
};
