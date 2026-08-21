import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Poste, PosteRequest,
  Competence, CompetenceRequest,
  DomaineCompetence, DomaineCompetenceRequest,
  Certificat, CertificatRequest,
  EmployeCompetence, EmployeCompetenceRequest,
  CategorieCompetence,
  Projet, ProjetRequest
} from '../models/entreprise.model';
import { EmployeRequest, EmployeResponse } from '../models/Employe.model';

/**
 * Service Angular regroupant tous les appels HTTP liés aux données de l'entreprise :
 * postes, compétences, domaines, certificats, employés et leurs liaisons.
 * Ces données sont utilisées par le backend pour construire le profil capacitaire
 * envoyé au service IA lors de la génération de la matrice de conformité.
 */
@Injectable({ providedIn: 'root' })
export class EntrepriseService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  // ─── Postes ────────────────────────────────────────────────────────────────

  listerPostes(): Observable<Poste[]> {
    return this.http.get<Poste[]>(`${this.base}/poste/`);
  }

  creerPoste(req: PosteRequest): Observable<Poste> {
    return this.http.post<Poste>(`${this.base}/poste/`, req);
  }

  // ─── Compétences ───────────────────────────────────────────────────────────

  listerCompetences(): Observable<Competence[]> {
    return this.http.get<Competence[]>(`${this.base}/competence/`);
  }

  creerCompetence(req: CompetenceRequest): Observable<Competence> {
    return this.http.post<Competence>(`${this.base}/competence/`, req);
  }

  // ─── Catégories de compétences ─────────────────────────────────────────────

  listerCategoriesCompetence(): Observable<CategorieCompetence[]> {
    return this.http.get<CategorieCompetence[]>(`${this.base}/categorie_competence/`);
  }

  // ─── Domaines de compétence ────────────────────────────────────────────────

  listerDomaines(): Observable<DomaineCompetence[]> {
    return this.http.get<DomaineCompetence[]>(`${this.base}/domaine_competence/`);
  }

  creerDomaine(req: DomaineCompetenceRequest): Observable<DomaineCompetence> {
    return this.http.post<DomaineCompetence>(`${this.base}/domaine_competence/`, req);
  }

  // ─── Employés ──────────────────────────────────────────────────────────────

  listerEmployes(): Observable<EmployeResponse[]> {
    return this.http.get<EmployeResponse[]>(`${this.base}/employe/`);
  }

  creerEmploye(req: EmployeRequest): Observable<EmployeResponse> {
    return this.http.post<EmployeResponse>(`${this.base}/employe/`, req);
  }

  // ─── Compétences d'un employé ──────────────────────────────────────────────

  listerEmployeCompetences(): Observable<EmployeCompetence[]> {
    return this.http.get<EmployeCompetence[]>(`${this.base}/employe_competence/`);
  }

  ajouterCompetenceEmploye(req: EmployeCompetenceRequest): Observable<EmployeCompetence> {
    return this.http.post<EmployeCompetence>(`${this.base}/employe_competence/`, req);
  }

  // ─── Certificats ───────────────────────────────────────────────────────────

  listerCertificats(): Observable<Certificat[]> {
    return this.http.get<Certificat[]>(`${this.base}/certificat/`);
  }

  creerCertificat(req: CertificatRequest): Observable<Certificat> {
    return this.http.post<Certificat>(`${this.base}/certificat/`, req);
  }

  // ─── Projets ───────────────────────────────────────────────────────────────

  listerProjets(): Observable<Projet[]> {
    return this.http.get<Projet[]>(`${this.base}/projet/`);
  }

  creerProjet(req: ProjetRequest): Observable<Projet> {
    return this.http.post<Projet>(`${this.base}/projet/`, req);
  }
}
