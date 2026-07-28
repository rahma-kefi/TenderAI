export interface Exigence {
  id: number;
  description: string;
  typeExigence: string;
  niveauPriorite: string;
  estObligatoire: boolean;
  motsCles?: string[];
  referenceDocument?: string;
  pageOrigine?: number;
  statutValidation?: string;
  commentaire?: string;
}
