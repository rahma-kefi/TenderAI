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


/** Employé qui maîtrise une compétence, avec son niveau — inclus dans CompetenceDetail */
export interface EmployeMaitrise {
  idEmploye: number;
  nom: String;
  prenom: String;
  niveauMaitrise: number;
}

/** Compétence avec la liste des employés qui la maîtrisent — un seul appel API */
export interface CompetenceDetail {
  idCompetence: number;
  nom: String;
  categorie: CategorieCompetence | null;
  employes: EmployeMaitrise[];
}

/** Certificat avec le nom de l'employé inclus directement — un seul appel API */
export interface CertificatDetail {
  idCertificat: number;
  idEmploye: number;
  nomEmploye: String;
  prenomEmploye: String;
  nom: String;
  organisme: String;
  reference?: String;
  nomFichier?: String;
  documentType?: String;
  dateExpiration: String | null;
}

/** Projet employé avec le nom de l'employé et le domaine inclus — un seul appel API */
export interface ProjetDetail {
  idprojet: number;
  idEmploye: number;
  nomEmploye: String;
  prenomEmploye: String;
  titre: String;
  idDomaine: number;
  nomDomaine: String;
  description: String;
}


export interface PosteRequest {
  intitule: String;
}

export interface CompetenceRequest {
  nom: String;
  categorie: String;
}

export interface DomaineCompetenceRequest {
  nom: String;
  anneesExperience: number;
}

export interface CertificatRequest {
  idEmploye: number;
  nom: String;
  organisme: String;
  dateExpiration: String | null;
  reference?: String;
}

export interface EmployeCompetenceRequest {
  idEmploye: number;
  idCompetence: number;
  niveauMaitrise: number;
}

export interface ProjetRequest {
  idEmploye: number;
  titre: String;
  idDomaine: number;
  description: String;
}

/** Requête de création d'un projet entreprise avec liste multi-sélection de l'équipe */
export interface ProjetEntrepriseRequest {
  titre: String;
  description: String;
  idDomaine: number;
  idEmployes: number[];
}
