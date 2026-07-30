import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Jalon , JalonCreationRequest , JalonUpdateRequest} from '../models/jalon.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class JalonService {
  private apiUrl = `${environment.apiBaseUrl}/jalons`;

  constructor(private http: HttpClient) {}

  getByAppelOffresId(idAppelOffres: number): Observable<Jalon[]> {
    return this.http.get<Jalon[]>(`${this.apiUrl}/appel-offres/${idAppelOffres}`);
  }

  creerManuellement(idAppelOffres: number, dto: JalonCreationRequest): Observable<Jalon> {
    return this.http.post<Jalon>(`${this.apiUrl}/appel-offres/${idAppelOffres}`, dto);
  }

  modifier(idAppelOffres: number, idJalon: number, dto: JalonUpdateRequest): Observable<Jalon> {
    return this.http.put<Jalon>(`${this.apiUrl}/appel-offres/${idAppelOffres}/${idJalon}`, dto);
  }

  valider(idAppelOffres: number, idJalon: number): Observable<Jalon> {
    return this.http.post<Jalon>(`${this.apiUrl}/appel-offres/${idAppelOffres}/${idJalon}/valider`, {});
  }

  rejeter(idAppelOffres: number, idJalon: number): Observable<Jalon> {
    return this.http.post<Jalon>(`${this.apiUrl}/appel-offres/${idAppelOffres}/${idJalon}/rejeter`, {});
  }
}

