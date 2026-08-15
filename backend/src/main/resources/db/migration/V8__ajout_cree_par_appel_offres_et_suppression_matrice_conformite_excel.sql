-- TenderAI — V8 : Ajout creePar appel offres et suppression du sauvegarde fichier excel 


--1. suppression de la sauvegarde du fichier excel
ALTER TABLE appel_offres DROP COLUMN matrice_conformite_excel;

--2.ajout de l'attribut cree par
ALTER TABLE appel_offres ADD COLUMN cree_par VARCHAR(100);
UPDATE appel_offres SET cree_par = traite_par;
ALTER TABLE appel_offres ALTER COLUMN cree_par SET NOT NULL;


