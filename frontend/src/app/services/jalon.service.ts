import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Jalon } from '../models/jalon.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class JalonService {
  private apiUrl = `${environment.apiBaseUrl}/jalons`;

  constructor(private http: HttpClient) {}

  getByAppelOffresId(aoId: number): Observable<Jalon[]> {
    return this.http.get<Jalon[]>(`${this.apiUrl}/appel-offres/${aoId}`);
  }

  valider(aoId: number, id: number): Observable<Jalon> {
    return this.http.post<Jalon>(`${this.apiUrl}/appel-offres/${aoId}/${id}/valider`, {});
  }

  rejeter(aoId: number, id: number): Observable<Jalon> {
    return this.http.post<Jalon>(`${this.apiUrl}/appel-offres/${aoId}/${id}/rejeter`, {});
  }
}
