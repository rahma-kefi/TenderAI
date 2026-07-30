import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Lot, LotCreationRequest } from '../models/lot.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class LotService {
  private apiUrl = `${environment.apiBaseUrl}/lots`;

  constructor(private http: HttpClient) {}

  getByAppelOffresId(idAppelOffres: number): Observable<Lot[]> {
    return this.http.get<Lot[]>(`${this.apiUrl}/appel-offres/${idAppelOffres}`);
  }

  creer(idAppelOffres: number, dto: LotCreationRequest): Observable<Lot> {
    return this.http.post<Lot>(`${this.apiUrl}/appel-offres/${idAppelOffres}`, dto);
  }

}

