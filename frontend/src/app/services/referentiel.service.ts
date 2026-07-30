import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { TypeExigence, Niveau } from '../models/referentiels.model';
import { environment } from '../../environments/environment';

// services/referentiel.service.ts
@Injectable({ providedIn: 'root' })
export class ReferentielService {
  private http = inject(HttpClient);

  listerTypesExigence(): Observable<TypeExigence[]> {
    return this.http.get<TypeExigence[]>(`${environment.apiBaseUrl}/type_exigence/`);
  }

  listerNiveaux(): Observable<Niveau[]> {
    return this.http.get<Niveau[]>(`${environment.apiBaseUrl}/niveau/`);
  }
}