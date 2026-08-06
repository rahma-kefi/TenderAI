export type Role = 'CHEF_PROJET' | 'COMMERCIAL';
export type StatutValidation = 'ATT' | 'VAL' | 'REJ';

export interface DemandeInscriptionRequest {
  nom: string;
  prenom: string;
  email: string;
  username: string;
  role: Role;
}

export interface DemandeInscriptionResponse {
  idDemande: number;
  nom: string;
  prenom: string;
  email: string;
  username: string;
  role: Role;
  dateCreation: string;
  statutValidation: StatutValidation;
  raisonRejet: string | null;
  dateTraitement: string | null;
  traite_par: string | null;
}
