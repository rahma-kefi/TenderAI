import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Exigence } from '../models/exigence.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ExigenceService {
  private apiUrl = `${environment.apiBaseUrl}/exigences`;

  constructor(private http: HttpClient) {}

  getByAppelOffresId(aoId: number): Observable<Exigence[]> {
    return this.http.get<Exigence[]>(`${this.apiUrl}/appel-offres/${aoId}`);
  }

  valider(aoId: number, id: number): Observable<Exigence> {
    return this.http.post<Exigence>(`${this.apiUrl}/appel-offres/${aoId}/${id}/valider`, {});
  }

  rejeter(aoId: number, id: number): Observable<Exigence> {
    return this.http.post<Exigence>(`${this.apiUrl}/appel-offres/${aoId}/${id}/rejeter`, {});
  }
}
