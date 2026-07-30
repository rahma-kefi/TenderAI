import {StatutValidation,OrigineDonnee } from './enums';

export interface Jalon {
  idJalon: number;
  libelle: string;
  datePrevue: string;
  pageSource: number | null;
  origine: OrigineDonnee;
  statutValidation: StatutValidation;
  traitePar: string | null;
  idAppelOffres: number;
}


export interface JalonCreationRequest extends
  Pick<Jalon,'libelle'|'datePrevue'>{}

export interface JalonUpdateRequest extends Pick<Jalon,'libelle'|'datePrevue'>{}
