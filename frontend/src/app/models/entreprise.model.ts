export interface Poste {
  idPoste: number;
  intitule: string;
}

export interface CategorieCompetence {
  id: number;
  code: string;
  libelle: string;
}

export interface Competence {
  idCompetence: number;
  nom: string;
  categorie: CategorieCompetence | null; // Le backend renvoie un objet, pas une string
}

export interface DomaineCompetence {
  id: number;
  nom: string;
  anneesExperience: number;
}

export interface Certificat {
  idCertificat: number;
  idEmploye: number;
  nom: string;
  organisme: string;
  dateExpiration: string | null; // ISO date string ou null si pas d'expiration
}

export interface EmployeCompetence {
  id: number;
  idEmploye: number;
  idCompetence: number;
  niveauMaitrise: number; // 1 à 5
}

export interface Projet {
  idprojet: number;
  idEmploye: number;
  titre: string;
  idDomaine: number;
  description: string;
}


export interface PosteRequest {
  intitule: string;
}

export interface CompetenceRequest {
  nom: string;
  categorie: string;
}

export interface DomaineCompetenceRequest {
  nom: string;
  anneesExperience: number;
}

export interface CertificatRequest {
  idEmploye: number;
  nom: string;
  organisme: string;
  dateExpiration: string | null;
}

export interface EmployeCompetenceRequest {
  idEmploye: number;
  idCompetence: number;
  niveauMaitrise: number;
}

export interface ProjetRequest {
  idEmploye: number;
  titre: string;
  idDomaine: number;
  description: string;
}
