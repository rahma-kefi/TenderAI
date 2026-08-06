import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  DemandeInscriptionRequest,
  DemandeInscriptionResponse
} from '../models/demande-inscription.model';

@Injectable({ providedIn: 'root' })
export class DemandeInscriptionService {
  private readonly baseUrl = `${environment.apiBaseUrl}/demande-inscription`;

  constructor(private http: HttpClient) {}

  /**
   * Soumet une demande d'inscription — endpoint PUBLIC, pas de JWT requis.
   * L'intercepteur n'ajoutera pas de token si sessionStorage est vide.
   */
  soumettre(req: DemandeInscriptionRequest): Observable<DemandeInscriptionResponse> {
    return this.http.post<DemandeInscriptionResponse>(`${this.baseUrl}/`, req);
  }

  /** Liste toutes les demandes — ADMIN uniquement */
  listerTout(): Observable<DemandeInscriptionResponse[]> {
    return this.http.get<DemandeInscriptionResponse[]>(`${this.baseUrl}/`);
  }

  /** Approuve une demande et crée le compte Keycloak — ADMIN uniquement */
  approuver(id: number): Observable<DemandeInscriptionResponse> {
    return this.http.post<DemandeInscriptionResponse>(`${this.baseUrl}/${id}/approuver`, {});
  }

  /** Rejette une demande avec une raison — ADMIN uniquement */
  rejeter(id: number, raisonRejet: string): Observable<DemandeInscriptionResponse> {
    return this.http.post<DemandeInscriptionResponse>(`${this.baseUrl}/${id}/rejeter`, { raisonRejet });
  }
}
