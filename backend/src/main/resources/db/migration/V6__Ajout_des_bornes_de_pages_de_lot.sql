-- TenderAI — V6 : Ajout des bornes de pages

ALTER TABLE lot ADD COLUMN page_source_debut INTEGER;
ALTER TABLE lot ADD COLUMN page_source_fin INTEGER;

