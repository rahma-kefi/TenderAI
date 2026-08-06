-- TenderAI — Migration V4
-- Mise à jour de la contrainte CHECK sur le statut de appel_offres
-- pour correspondre au code Java et Frontend (ENC, VLD au lieu de ANC, VAL)

ALTER TABLE appel_offres DROP CONSTRAINT IF EXISTS appel_offres_statut_check;
ALTER TABLE appel_offres ADD CONSTRAINT appel_offres_statut_check CHECK (statut IN ('TEL','ENC','ANA','VLD'));
