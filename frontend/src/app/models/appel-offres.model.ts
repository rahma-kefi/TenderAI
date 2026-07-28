export interface AppelOffres {
  id: number;
  reference: string;
  titre: string;
  organismeClient?: string;
  description?: string;
  budgetEstime?: number;
  dateLimiteReponse?: string;
  statut: string;
  dateCreation?: string;
  datePrevue?: string;
}
