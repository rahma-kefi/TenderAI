export interface Jalon {
  id: number;
  description: string;
  dateEstimee?: string;
  typeJalon: string;
  criticite: string;
  estObligatoire: boolean;
  referenceDocument?: string;
  pageOrigine?: number;
  statutValidation?: string;
  commentaire?: string;
}
