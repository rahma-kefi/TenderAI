import { StatutValidation, OrigineDonnee } from "./enums";
import { TypeExigence,Niveau } from "./referentiels.model";


// Ce que le backend RENVOIE (GET) — miroir exact de ExigenceResponse.java
export interface Exigence {
  idExigence: number;
  type: TypeExigence;              
  libelle: string;
  description: string | null;
  niveau: Niveau;                  
  origine: OrigineDonnee;
  pageSource: number | null;
  statutValidation: StatutValidation;
  traitePar: string | null;
  dateCreation: string;
  idAppelOffres: number;
  idLot: number | null;
}


// Ce que tu envoies pour créer 
export interface ExigenceCreationRequest extends
  Pick<Exigence, 'libelle' | 'description'>  {
    idTypeExigence: number;
    idNiveau: number;
    idLot?: number;
  };

  export type ExigenceUpdateRequest =
  Pick<Exigence, 'libelle' | 'description'> & {
    idNiveau: number;
  };
