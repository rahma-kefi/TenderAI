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
  reference?: string;
  nomFichier?: string;    // nom du fichier original
  documentType?: string; // content-type (ex: application/pdf)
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

/** Représentation allégée d'un membre d'équipe retournée dans ProjetEntreprise */
export interface EmployeSimple {
  idEmploye: number;
  nom: string;
  prenom: string;
}

/** Projet réalisé par l'entreprise avec son équipe associée */
export interface ProjetEntreprise {
  idProjetEntreprise: number;
  titre: string;
  description: string;
  idDomaine: number;
  nomDomaine: string;
  equipe: EmployeSimple[];
}

// ─── Requêtes (Request) ─────────────────────────────────────────────────────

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
  reference?: string;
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

/** Requête de création d'un projet entreprise avec liste multi-sélection de l'équipe */
export interface ProjetEntrepriseRequest {
  titre: string;
  description: string;
  idDomaine: number;
  idEmployes: number[];
}
