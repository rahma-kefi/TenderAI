import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Exigence, ExigenceUpdateRequest, ExigenceCreationRequest } from '../models/exigence.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ExigenceService {
  private apiUrl = `${environment.apiBaseUrl}/exigences`;

  constructor(private http: HttpClient) {}

  getByAppelOffresId(idAppelOffres: number): Observable<Exigence[]> {
    return this.http.get<Exigence[]>(`${this.apiUrl}/appel-offres/${idAppelOffres}`);
  }

  creerManuellement(idAppelOffres: number, dto: ExigenceCreationRequest): Observable<Exigence> {
    return this.http.post<Exigence>(`${this.apiUrl}/appel-offres/${idAppelOffres}`, dto);
  }

  modifier(idAppelOffres: number, idExigence: number, dto: ExigenceUpdateRequest): Observable<Exigence> {
    return this.http.put<Exigence>(`${this.apiUrl}/appel-offres/${idAppelOffres}/${idExigence}`, dto);
  }

  valider(idAppelOffres: number, idExigence: number): Observable<Exigence> {
    return this.http.post<Exigence>(`${this.apiUrl}/appel-offres/${idAppelOffres}/${idExigence}/valider`, {});
  }

  rejeter(idAppelOffres: number, idExigence: number): Observable<Exigence> {
    return this.http.post<Exigence>(`${this.apiUrl}/appel-offres/${idAppelOffres}/${idExigence}/rejeter`, {});
  }
}
