import { StatutTraitement } from "./enums";

export interface AppelOffres {
  idAppelOffres: number;
  reference: string;
  titre: string;
  organismeClient: string;
  dateLimiteReponse: string;     
  dateTeleversement: string;     
  budgetEstime: number | null;
  statut: StatutTraitement;
  nomFichierOriginal: string;
  contentType: string;
  traitePar?: string;
}

export interface AppelOffresCreationRequest extends
  Pick<AppelOffres, 'reference' | 'titre' | 'organismeClient' | 'dateLimiteReponse'>  {
    budgetEstime?: number;  // optionnel, jamais null — juste absent si non renseigné
  };