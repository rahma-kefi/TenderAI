import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Poste, PosteRequest,
  Competence, CompetenceRequest, CompetenceDetail,
  DomaineCompetence, DomaineCompetenceRequest,
  Certificat, CertificatRequest, CertificatDetail,
  EmployeCompetence, EmployeCompetenceRequest,
  CategorieCompetence,
  Projet, ProjetRequest, ProjetDetail,
  ProjetEntreprise, ProjetEntrepriseRequest
} from '../models/entreprise.model';
import { EmployeRequest, EmployeResponse } from '../models/Employe.model';


@Injectable({ providedIn: 'root' })
export class EntrepriseService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;


  listerPostes(): Observable<Poste[]> {
    return this.http.get<Poste[]>(`${this.base}/poste/`);
  }

  creerPoste(req: PosteRequest): Observable<Poste> {
    return this.http.post<Poste>(`${this.base}/poste/`, req);
  }


  listerCompetences(): Observable<Competence[]> {
    return this.http.get<Competence[]>(`${this.base}/competence/`);
  }

  creerCompetence(req: CompetenceRequest): Observable<Competence> {
    return this.http.post<Competence>(`${this.base}/competence/`, req);
  }


  listerCategoriesCompetence(): Observable<CategorieCompetence[]> {
    return this.http.get<CategorieCompetence[]>(`${this.base}/categorie_competence/`);
  }


  listerDomaines(): Observable<DomaineCompetence[]> {
    return this.http.get<DomaineCompetence[]>(`${this.base}/domaine_competence/`);
  }

  creerDomaine(req: DomaineCompetenceRequest): Observable<DomaineCompetence> {
    return this.http.post<DomaineCompetence>(`${this.base}/domaine_competence/`, req);
  }


  listerEmployes(): Observable<EmployeResponse[]> {
    return this.http.get<EmployeResponse[]>(`${this.base}/employe/`);
  }

  creerEmploye(req: EmployeRequest): Observable<EmployeResponse> {
    return this.http.post<EmployeResponse>(`${this.base}/employe/`, req);
  }


  listerEmployeCompetences(): Observable<EmployeCompetence[]> {
    return this.http.get<EmployeCompetence[]>(`${this.base}/employe_competence/`);
  }

  ajouterCompetenceEmploye(req: EmployeCompetenceRequest): Observable<EmployeCompetence> {
    return this.http.post<EmployeCompetence>(`${this.base}/employe_competence/`, req);
  }


  listerCertificats(): Observable<Certificat[]> {
    return this.http.get<Certificat[]>(`${this.base}/certificat/`);
  }

  creerCertificat(req: CertificatRequest, fichier: File): Observable<Certificat> {
    const formData = new FormData();
    // Partie JSON — le backend lit @RequestPart("donnees")
    const blob = new Blob([JSON.stringify(req)], { type: 'application/json' });
    formData.append('donnees', blob);
    // Partie fichier — le backend lit @RequestPart("fichier")
    formData.append('fichier', fichier, fichier.name);
    return this.http.post<Certificat>(`${this.base}/certificat/`, formData);
  }

  telechargerDocument(idCertificat: number): Observable<Blob> {
    return this.http.get(`${this.base}/certificat/${idCertificat}/document`, { responseType: 'blob' });
  }


  listerProjets(): Observable<Projet[]> {
    return this.http.get<Projet[]>(`${this.base}/projet/`);
  }

  creerProjet(req: ProjetRequest): Observable<Projet> {
    return this.http.post<Projet>(`${this.base}/projet/`, req);
  }


  listerProjetsEntreprise(): Observable<ProjetEntreprise[]> {
    return this.http.get<ProjetEntreprise[]>(`${this.base}/projet-entreprise/`);
  }

  creerProjetEntreprise(req: ProjetEntrepriseRequest): Observable<ProjetEntreprise> {
    return this.http.post<ProjetEntreprise>(`${this.base}/projet-entreprise/`, req);
  }

  // ─── Endpoints agrégés pour le Lazy Loading du Profil Entreprise ───────────

  /** Renvoie les compétences avec la liste des employés associés incluse (1 seul appel API). */
  listerCompetencesAvecEmployes(): Observable<CompetenceDetail[]> {
    return this.http.get<CompetenceDetail[]>(`${this.base}/competence/details`);
  }

  /** Renvoie les certificats avec le nom de l'employé inclus (1 seul appel API). */
  listerCertificatsAvecEmployes(): Observable<CertificatDetail[]> {
    return this.http.get<CertificatDetail[]>(`${this.base}/certificat/details`);
  }

  /** Renvoie les projets avec le nom de l'employé et du domaine inclus (1 seul appel API). */
  listerProjetsAvecDetails(): Observable<ProjetDetail[]> {
    return this.http.get<ProjetDetail[]>(`${this.base}/projet/details`);
  }
}

