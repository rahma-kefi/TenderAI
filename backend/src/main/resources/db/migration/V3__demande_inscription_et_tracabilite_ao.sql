-- TenderAI — V4 : traçabilité appel_offres + demande d'inscription 


-- ---------------------------------------------------------
-- 1. Traçabilité sur appel_offres : qui l'a traité (pas besoin de cet attribut dans exigence et jalon)
--seul qui a traité l'appel d'offre peux manipuler ces exigences et jalons
-- ---------------------------------------------------------
ALTER TABLE appel_offres
    ADD COLUMN traite_par VARCHAR(100);

ALTER TABLE exigence 
    DROP COLUMN traite_par;

ALTER TABLE jalon 
    DROP COLUMN traite_par;

-- ---------------------------------------------------------
-- 2. Demande d'inscription (auto-inscription + validation admin)
-- ---------------------------------------------------------
CREATE TABLE demande_inscription (
    id_demande      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom             VARCHAR(100) NOT NULL,
    prenom          VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    role_demande    VARCHAR(20)  NOT NULL,
    statut          VARCHAR(10)  NOT NULL DEFAULT 'ATT'
                    CHECK (statut IN ('ATT','VAL','REJ')),
    date_creation    TIMESTAMP NOT NULL DEFAULT now(),
    raison_rejet    VARCHAR(255),
    date_traitement TIMESTAMP,
    traite_par      VARCHAR(100)
);

COMMENT ON COLUMN demande_inscription.statut IS 'ATT=En attente, VAL=Validee, REJ=Rejetee';
COMMENT ON COLUMN demande_inscription.traite_par IS 'preferred_username de l''admin, tire du JWT au moment de la decision - pas de FK';
