import { Injectable } from '@angular/core';
import { HttpClient, HttpEvent, HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AppelOffres } from '../models/appel-offres.model';
import { MatriceConformite } from '../models/matrice-conformite.model';
import { ChefProjetDisponible } from '../models/chef-projet-disponible.model';

@Injectable({
  providedIn: 'root'
})
export class AppelOffresService {

  private readonly apiUrl = `${environment.apiBaseUrl}/appels-offres`;

  constructor(private http: HttpClient) {}

 
   // Le token Bearer est ajouté automatiquement par l'intercepteur Keycloak.
   
  getAll(): Observable<AppelOffres[]> {
    return this.http.get<AppelOffres[]>(`${this.apiUrl}/`);
  }

  getById(id: number): Observable<AppelOffres> {
    return this.http.get<AppelOffres>(`${this.apiUrl}/${id}`);
  }

  create(donnees: any, fichier: File): Observable<HttpEvent<AppelOffres>> {
    const formData = new FormData();
    formData.append('donnees', new Blob([JSON.stringify(donnees)], { type: 'application/json' }), 'donnees.json');
    formData.append('fichier', fichier);

    return this.http.post<AppelOffres>(`${this.apiUrl}/`, formData, {
      reportProgress: true,
      observe: 'events'
    });
  }


  getDocument(id: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${id}/document`, { responseType: 'blob' });
  }

  /** Retourne la réponse HTTP complète (headers + body) pour lire le vrai Content-Type du document. */
  getDocumentAvecHeaders(id: number): Observable<HttpResponse<Blob>> {
    return this.http.get(`${this.apiUrl}/${id}/document`, {
      observe: 'response' as 'response',
      responseType: 'blob' as 'blob'
    });
  }


  getChefProjetDisponibles(): Observable<ChefProjetDisponible[]>{
    return this.http.get<ChefProjetDisponible[]>(`${this.apiUrl}/chef-projet-disponibles`);
  }


  extraire(id: number): Observable<{ exigencesCreees: number; jalonsCreees: number }> {
    return this.http.post<{ exigencesCreees: number; jalonsCreees: number }>(
      `${this.apiUrl}/${id}/extraire`,
      {}
    );
  }

  
  chargerMatrice(id: number): Observable<MatriceConformite | null> {
    return this.http.get<MatriceConformite | null>(`${this.apiUrl}/${id}/matrice`);
  }

  
  genererMatrice(id: number): Observable<MatriceConformite> {
    return this.http.post<MatriceConformite>(`${this.apiUrl}/${id}/matrice`, {});
  }

 
  telechargerMatriceExcel(id: number): Observable<HttpResponse<Blob>> {
    return this.http.get(`${this.apiUrl}/${id}/matrice/excel`, { 
      observe: 'response' as 'response', 
      responseType: 'blob' as 'blob'
    });
  }

  validerAppelOffres(id:Number):Observable<AppelOffres>{
    return this.http.post<AppelOffres>(`${this.apiUrl}/${id}/valider`, {});
  }
}
