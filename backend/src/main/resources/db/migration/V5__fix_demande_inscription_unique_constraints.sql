-- TenderAI — V5 : fix demande inscription constraints

--Supprimer les contraintes unique sur  email et username
ALTER TABLE demande_inscription DROP CONSTRAINT IF EXISTS demande_inscription_email_key;
ALTER TABLE demande_inscription DROP CONSTRAINT IF EXISTS demande_inscription_username_key;


--Index Unique Partiel sur email
--Unique seulement pour les statut En Attente et Validé
CREATE UNIQUE Index idx_demande_email_active_unique ON demande_inscription(email) WHERE statut IN ('ATT','VAL');

--Index Unique Partiel su username
CREATE UNIQUE Index idx_demande_username_active_unique ON demande_inscription(username) WHERE statut IN ('ATT','VAL');

