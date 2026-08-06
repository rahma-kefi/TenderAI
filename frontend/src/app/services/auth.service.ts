import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap, of, BehaviorSubject, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { environment } from '../../environments/environment';
import { JwtPayload, TokenResponse } from '../models/auth.model';

const ACCESS_TOKEN_KEY = 'tenderai_access_token';
const REFRESH_TOKEN_KEY = 'tenderai_refresh_token';

/** Profil utilisateur simplifié exposé aux composants. */
export interface UserProfile {
  username: string;
  email: string;
  roles: string[];
}

/**
 * Seul point de contact du frontend avec l'authentification.
 * Ne parle jamais à Keycloak : uniquement à auth-service, via le Gateway
 * (POST /auth/login, /auth/refresh, /auth/logout).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {

  private readonly authenticated = signal<boolean>(!!this.getAccessToken());

  private userSubject = new BehaviorSubject<UserProfile | null>(this.buildUserProfile());
  
  /**
   * Observable du profil utilisateur courant.
   * Emets le profil à chaque connexion/déconnexion.
   */
  readonly user$ = this.userSubject.asObservable();

  constructor(private http: HttpClient, private router: Router) {}

  login(username: string, password: string): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${environment.authApiUrl}/login`, { username, password })
      .pipe(tap((res) => this.storeTokens(res)));
  }

  logout(): void {
    const refreshToken = this.getRefreshToken();
    sessionStorage.removeItem(ACCESS_TOKEN_KEY);
    sessionStorage.removeItem(REFRESH_TOKEN_KEY);
    this.authenticated.set(false);
    this.userSubject.next(null); // Clear the profile

    if (refreshToken) {
      // Best-effort : on quitte de toute façon côté frontend même si
      // la révocation auprès de Keycloak échoue côté serveur.
      this.http.post(`${environment.authApiUrl}/logout`, { refreshToken }).subscribe({ error: () => {} });
    }

    this.router.navigate(['/login']);
  }

  /**
   * Rafraîchit le access_token à partir du refresh_token stocké en session.
   * Met à jour les tokens en cas de succès, déconnecte en cas d'échec.
   */
  refreshToken(): Observable<TokenResponse> {
    const refreshToken = this.getRefreshToken();
    if (!refreshToken) {
      this.logout();
      return throwError(() => new Error('Aucun refresh_token disponible'));
    }
    return this.http
      .post<TokenResponse>(`${environment.authApiUrl}/refresh`, { refreshToken })
      .pipe(
        tap((res) => this.storeTokens(res)),
        catchError((err) => {
          console.error('[AuthService] Impossible de rafraîchir le token, déconnexion.');
          this.logout();
          return throwError(() => err);
        })
      );
  }

  isAuthenticated(): boolean {
    return this.authenticated();
  }

  getAccessToken(): string | null {
    return sessionStorage.getItem(ACCESS_TOKEN_KEY);
  }

  getRefreshToken(): string | null {
    return sessionStorage.getItem(REFRESH_TOKEN_KEY);
  }

  getUsername(): string {
    return this.decodedToken()?.preferred_username ?? 'Utilisateur';
  }

  getRoles(): string[] {
    return this.decodedToken()?.realm_access?.roles ?? [];
  }

  /**
   * Construit le profil utilisateur depuis le JWT stocké localement.
   */
  getUserProfile(): UserProfile | null {
    return this.userSubject.getValue();
  }

  private buildUserProfile(): UserProfile | null {
    const payload = this.decodedToken();
    if (!payload) return null;
    return {
      username: payload.preferred_username ?? '',
      email: payload.email ?? '',
      roles: payload.realm_access?.roles ?? []
    };
  }

  private storeTokens(res: TokenResponse): void {
    sessionStorage.setItem(ACCESS_TOKEN_KEY, res.accessToken);
    sessionStorage.setItem(REFRESH_TOKEN_KEY, res.refreshToken);
    this.authenticated.set(true);
    this.userSubject.next(this.buildUserProfile());
  }

  /** Décodage manuel du payload JWT (base64url) - aucune dépendance externe nécessaire. */
  private decodedToken(): JwtPayload | null {
    const token = this.getAccessToken();
    if (!token) return null;
    try {
      const payload = token.split('.')[1];
      const json = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
      return JSON.parse(json) as JwtPayload;
    } catch {
      return null;
    }
  }
}
