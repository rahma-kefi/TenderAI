import { Injectable } from '@angular/core';
import { HttpClient, HttpEvent, HttpEventType } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AppelOffres,AppelOffresCreationRequest } from '../models/appel-offres.model';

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
    return this.http.get<AppelOffres[]>(`${this.apiUrl}/`);
  }

  getById(id: number): Observable<AppelOffres> {
    return this.http.get<AppelOffres>(`${this.apiUrl}/${id}`);
  }

  create(donnees: any, fichier: File): Observable<HttpEvent<AppelOffres>> {
  const formData = new FormData();
  formData.append('donnees', new Blob([JSON.stringify(donnees)], { type: 'application/json' }));
  formData.append('fichier', fichier);

  return this.http.post<AppelOffres>(`${this.apiUrl}/`, formData, {
    reportProgress: true,
    observe: 'events'
  });
}

  exportCsv(id: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${id}/export`, { responseType: 'blob' });
  }

  getDocument(id: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${id}/document`, { responseType: 'blob' });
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

  genererMatrice(id: number): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/${id}/matrice`);
  }

  telechargerMatriceExcel(id: number, matrice: any): Observable<Blob> {
    return this.http.post(`${this.apiUrl}/${id}/matrice/excel`, matrice, { responseType: 'blob' });
  }
}
