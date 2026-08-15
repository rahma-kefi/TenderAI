-- Ajout deux attributs pour stocker la matrice de conformité générée par l'IA.

--pour stocker le fichier excel
ALTER TABLE appel_offres ADD COLUMN matrice_conformite_excel BYTEA;
--pour stocker les donnees json
ALTER TABLE appel_offres ADD COLUMN matrice_conformite_json TEXT;
