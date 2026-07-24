import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AppelOffres } from '../models/appel-offres.model';

@Injectable({
  providedIn: 'root'
})
export class AppelOffresService {

  private readonly apiUrl = `${environment.apiBaseUrl}/appels-offres`;

  constructor(private http: HttpClient) {}

  /**
   * Récupère la liste de tous les appels d'offres depuis le backend.
   * La requête passe automatiquement par le Gateway (port 8080).
   * Le token Bearer est ajouté automatiquement par l'intercepteur Keycloak.
   */
  getAll(): Observable<AppelOffres[]> {
    return this.http.get<AppelOffres[]>(this.apiUrl);
  }

  /**
   * Déclenche l'extraction IA pour un appel d'offres donné (par son ID).
   */
  extraire(id: number): Observable<{ exigencesCreees: number; jalonsCreees: number }> {
    return this.http.post<{ exigencesCreees: number; jalonsCreees: number }>(
      `${this.apiUrl}/${id}/extraire`,
      {}
    );
  }
}
