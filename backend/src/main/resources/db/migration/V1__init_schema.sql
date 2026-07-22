-- =========================================================
-- TenderAI — Schéma initial
-- =========================================================

CREATE TABLE appel_offres (
                              id_appel_offres      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              reference             VARCHAR(100) NOT NULL UNIQUE,
                              titre                 VARCHAR(255) NOT NULL,
                              organisme_client      VARCHAR(255) NOT NULL,
                              date_limite_reponse   DATE NOT NULL,
                              date_televersement    TIMESTAMP NOT NULL DEFAULT now(),
                              budget_estime         NUMERIC(15,2),
                              statut                VARCHAR(3) NOT NULL DEFAULT 'TEL'
                                  CHECK (statut IN ('TEL','ANC','ANA','VAL')),
                              contenu_document      BYTEA NOT NULL,
                              nom_fichier_original  VARCHAR(255) NOT NULL,
                              content_type          VARCHAR(150) NOT NULL
);

CREATE TABLE lot (
                     id_lot            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                     id_appel_offres   BIGINT NOT NULL REFERENCES appel_offres(id_appel_offres) ON DELETE CASCADE,
                     numero            VARCHAR(50) NOT NULL,
                     intitule          VARCHAR(255) NOT NULL
);

CREATE TABLE exigence (
                          id_exigence         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          id_appel_offres     BIGINT NOT NULL REFERENCES appel_offres(id_appel_offres) ON DELETE CASCADE,
                          id_lot              BIGINT REFERENCES lot(id_lot) ON DELETE SET NULL,
                          type                VARCHAR(20) NOT NULL
                              CHECK (type IN ('PROFIL','TECHNOLOGIE','CONFORMITE')),
                          libelle             VARCHAR(255) NOT NULL,
                          description         TEXT,
                          niveau              INT NOT NULL DEFAULT 3
                              CHECK (niveau BETWEEN 1 AND 5),
                          origine             VARCHAR(20) NOT NULL
                              CHECK (origine IN ('EXTRACTION_IA','SAISIE_MANUELLE')),
                          page_source         INT,
                          statut_validation   VARCHAR(3) NOT NULL DEFAULT 'ATT'
                              CHECK (statut_validation IN ('ATT','VAL','REJ')),
                          traite_par          VARCHAR(100),
                          date_creation       TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE jalon (
                       id_jalon            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       id_appel_offres     BIGINT NOT NULL REFERENCES appel_offres(id_appel_offres) ON DELETE CASCADE,
                       libelle             VARCHAR(255) NOT NULL,
                       date_prevue         DATE,
                       page_source         INT,
                       origine             VARCHAR(20) NOT NULL
                           CHECK (origine IN ('EXTRACTION_IA','SAISIE_MANUELLE')),
                       statut_validation   VARCHAR(3) NOT NULL DEFAULT 'ATT'
                           CHECK (statut_validation IN ('ATT','VAL','REJ')),
                       traite_par          VARCHAR(100),
                       date_creation       TIMESTAMP NOT NULL DEFAULT now()
);

-- Index sur les clés étrangères (les jointures fréquentes en profitent)
CREATE INDEX idx_lot_appel_offres      ON lot(id_appel_offres);
CREATE INDEX idx_exigence_appel_offres ON exigence(id_appel_offres);
CREATE INDEX idx_exigence_lot          ON exigence(id_lot);
CREATE INDEX idx_jalon_appel_offres    ON jalon(id_appel_offres);

-- Documentation des codes abrégés
COMMENT ON COLUMN appel_offres.statut IS 'TEL=Televerse, ANC=Analyse en cours, ANA=Analyse, VAL=Valide';
COMMENT ON COLUMN exigence.statut_validation IS 'ATT=En attente, VAL=Validee, REJ=Rejetee';
COMMENT ON COLUMN exigence.niveau IS 'Echelle 1 a 5 : 1 = priorite la plus haute, 5 = la plus basse';
COMMENT ON COLUMN jalon.statut_validation IS 'ATT=En attente, VAL=Validee, REJ=Rejetee';