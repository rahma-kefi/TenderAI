-- ============================================================
-- TenderAI — V1__init_schema.sql
-- Schéma basé sur le diagramme fourni (en attente de validation
-- de l'encadrant concernant Technologie/ProfilRequis — voir note)
-- ============================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ============================================================
-- UTILISATEUR
-- ============================================================
CREATE TABLE utilisateur (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    keycloak_id  VARCHAR(255) NOT NULL UNIQUE,
    nom          VARCHAR(255),
    email        VARCHAR(255)
);

-- ============================================================
-- APPEL_OFFRES
-- ============================================================
CREATE TABLE appel_offres (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reference             VARCHAR(100),
    titre                 VARCHAR(255) NOT NULL,
    organisme_client      VARCHAR(255),
    date_limite_reponse   DATE,
    budget_estime         NUMERIC(15,2),
    statut                VARCHAR(30) NOT NULL DEFAULT 'TELEVERSE',
    chemin_fichier_pdf    VARCHAR(500),

    CONSTRAINT chk_statut_traitement CHECK (statut IN (
        'TELEVERSE', 'ANALYSE_EN_COURS', 'ANALYSE', 'VALIDE'
    ))
);

-- ============================================================
-- LOT (optionnel — 0..1 exigence peut être rattachée à un lot)
-- ============================================================
CREATE TABLE lot (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appel_offres_id  UUID NOT NULL REFERENCES appel_offres(id) ON DELETE CASCADE,
    numero           VARCHAR(50),
    intitule         VARCHAR(255)
);

CREATE INDEX idx_lot_appel_offres ON lot(appel_offres_id);

-- ============================================================
-- EXIGENCE
-- NOTE: technologies/profils extraits vivent en texte libre dans
-- libelle/description pour l'instant (pas de catalogue dédié).
-- À réévaluer selon la réponse de l'encadrant sur BF-17.
-- ============================================================
CREATE TABLE exigence (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appel_offres_id    UUID NOT NULL REFERENCES appel_offres(id) ON DELETE CASCADE,
    lot_id             UUID REFERENCES lot(id) ON DELETE SET NULL,
    type               VARCHAR(30) NOT NULL,
    libelle            VARCHAR(500) NOT NULL,
    description        TEXT,
    obligatoire        BOOLEAN DEFAULT TRUE,
    page_source        INT,
    statut_validation  VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',
    validateur_id      UUID REFERENCES utilisateur(id),

    CONSTRAINT chk_type_exigence CHECK (type IN (
        'TECHNOLOGIE', 'PROFIL', 'CONFORMITE'
    )),
    CONSTRAINT chk_statut_validation_exigence CHECK (statut_validation IN (
        'EN_ATTENTE', 'VALIDEE', 'REJETEE'
    ))
);

CREATE INDEX idx_exigence_appel_offres ON exigence(appel_offres_id);
CREATE INDEX idx_exigence_lot ON exigence(lot_id);
CREATE INDEX idx_exigence_type ON exigence(type);
CREATE INDEX idx_exigence_validateur ON exigence(validateur_id);

-- ============================================================
-- JALON
-- ============================================================
CREATE TABLE jalon (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appel_offres_id    UUID NOT NULL REFERENCES appel_offres(id) ON DELETE CASCADE,
    libelle            VARCHAR(255) NOT NULL,
    date_prevue        DATE,
    page_source        INT,
    statut_validation  VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',
    validateur_id      UUID REFERENCES utilisateur(id),

    CONSTRAINT chk_statut_validation_jalon CHECK (statut_validation IN (
        'EN_ATTENTE', 'VALIDEE', 'REJETEE'
    ))
);

CREATE INDEX idx_jalon_appel_offres ON jalon(appel_offres_id);
CREATE INDEX idx_jalon_validateur ON jalon(validateur_id);
