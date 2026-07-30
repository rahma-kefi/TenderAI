export interface Lot {
  idLot: number;
  numero: string;
  intitule: string;
  idAppelOffres: number;
}

export interface LotCreationRequest extends Pick<Lot,'numero'|'intitule'>{}
