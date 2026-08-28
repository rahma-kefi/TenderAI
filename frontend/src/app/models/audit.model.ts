export interface AuditLog {
  idAudit: number;
  nomEntite: string;
  idEntite: number;
  action: string;
  champModifie: string | null;
  ancienneValeur: string | null;
  nouvelleValeur: string | null;
  utilisateur: string;
  dateAction: string; // ISO LocalDateTime from backend
}
