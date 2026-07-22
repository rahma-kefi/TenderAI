-- =========================================================
-- TenderAI — V2 : Référentiels type_exigence / niveau
--                 + table audit (traçabilité)
-- =========================================================

-- ---------------------------------------------------------
-- 1. Référentiels type_exigence et niveau
--    Remplacent l'ancien CHECK constraint sur exigence.type
--    et l'ancien CHECK 1-5 sur exigence.niveau : gérables en
--    base sans redéploiement de l'application.
-- ---------------------------------------------------------

CREATE TABLE type_exigence (
                                id_type_exigence  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                code              VARCHAR(20) NOT NULL UNIQUE, -- clé métier stable, utilisée par le code
                                libelle           VARCHAR(100) NOT NULL       -- texte affiché, modifiable librement
);

CREATE TABLE niveau (
                         id_niveau     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         valeur        INT NOT NULL UNIQUE,   -- préserve l'échelle 1-5 existante, utile pour le tri
                         description   VARCHAR(255)           -- texte libre associé au niveau
);

-- Seed à partir des valeurs jusqu'ici codées en dur (CHECK type / échelle 1-5)
INSERT INTO type_exigence (code, libelle) VALUES
    ('PROFIL',      'Profil requis'),
    ('TECHNOLOGIE', 'Technologie'),
    ('CONFORMITE',  'Conformite');

INSERT INTO niveau (valeur, description) VALUES
    (1, 'Critique'),
    (2, 'Haute'),
    (3, 'Moyenne'),
    (4, 'Basse'),
    (5, 'Faible');

-- Nouvelles colonnes FK sur exigence (nullable pour l'instant : les lignes
-- existantes n'ont pas encore de valeur, un NOT NULL immédiat ferait échouer l'ALTER)
ALTER TABLE exigence
    ADD COLUMN id_type_exigence BIGINT REFERENCES type_exigence(id_type_exigence),
    ADD COLUMN id_niveau        BIGINT REFERENCES niveau(id_niveau);

-- Migration des données existantes (type VARCHAR -> FK, niveau INT -> FK)
UPDATE exigence e
SET id_type_exigence = t.id_type_exigence
FROM type_exigence t
WHERE e.type = t.code;

UPDATE exigence e
SET id_niveau = n.id_niveau
FROM niveau n
WHERE e.niveau = n.valeur;

-- FK obligatoires une fois toutes les lignes migrées
ALTER TABLE exigence
    ALTER COLUMN id_type_exigence SET NOT NULL,
    ALTER COLUMN id_niveau SET NOT NULL;

-- Suppression des anciennes colonnes figées, désormais redondantes
ALTER TABLE exigence
    DROP COLUMN type,
    DROP COLUMN niveau;

CREATE INDEX idx_exigence_type_exigence ON exigence(id_type_exigence);
CREATE INDEX idx_exigence_niveau        ON exigence(id_niveau);

COMMENT ON TABLE type_exigence IS 'Referentiel des types d''exigence (remplace l''ancien CHECK constraint sur exigence.type)';
COMMENT ON TABLE niveau IS 'Referentiel des niveaux de priorite, echelle 1-5 configurable (remplace l''ancien CHECK sur exigence.niveau)';


-- ---------------------------------------------------------
-- 2. Table audit
--    Journal centralise et polymorphe : une seule table pour
--    tracer les actions sur n'importe quelle entite metier,
--    plutot qu'une table d'historique par entite.
-- ---------------------------------------------------------

CREATE TABLE audit (
                        id_audit          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        nom_entite        VARCHAR(50) NOT NULL,   -- ex: 'Exigence' -- identifie la table concernée
                        id_entite         BIGINT NOT NULL,        -- ex: 42        -- identifie la ligne concernée
                        action            VARCHAR(20) NOT NULL,   -- CREATE / UPDATE / VALIDATION / REJET...
                        champ_modifie     VARCHAR(100),
                        ancienne_valeur   TEXT,
                        nouvelle_valeur   TEXT,
                        utilisateur       VARCHAR(100) NOT NULL,  -- sub Keycloak (JWT) de l'auteur, ou SYSTEM
                        date_action       TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_entite ON audit(nom_entite, id_entite);
CREATE INDEX idx_audit_date   ON audit(date_action);

COMMENT ON TABLE audit IS 'Journal d''audit : historique des actions de validation/rejet/modification sur les entites metier';
COMMENT ON COLUMN audit.utilisateur IS 'Sub Keycloak (JWT) de l''auteur de l''action, ou SYSTEM';
