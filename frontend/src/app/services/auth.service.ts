import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable } from 'rxjs';
import { tap } from 'rxjs/operators';

export interface UserInfo {
  username: string;
  email: string;
  roles: string[];
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private userSubject = new BehaviorSubject<UserInfo | null>(null);
  public user$ = this.userSubject.asObservable();

  constructor(private http: HttpClient) {}

  /**
   * Appelle l'endpoint de la Gateway pour récupérer les infos de la session OAuth2 (cookie).
   */
  loadUserProfile(): Observable<UserInfo> {
    // On appelle directement la Gateway sur /me (définie dans notre AuthController)
    // Note: Pour que les cookies de session soient envoyés, withCredentials doit être vrai si 
    // on est sur un port différent, mais en prod le frontend et la gateway sont sur le même domaine.
    // En dev, le proxy (s'il existe) ou le paramètre global d'intercepteur gère ça.
    return this.http.get<UserInfo>('/me', { withCredentials: true }).pipe(
      tap(user => this.userSubject.next(user))
    );
  }

  getCurrentUser(): UserInfo | null {
    return this.userSubject.value;
  }

  hasRole(role: string): boolean {
    const user = this.getCurrentUser();
    if (!user || !user.roles) return false;
    return user.roles.includes(role);
  }

  logout(): void {
    // Rediriger vers l'endpoint de logout de la Gateway
    window.location.href = 'http://localhost:8080/logout';
  }
}
