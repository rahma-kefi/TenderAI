-- V9__Module : ressources et competences entreprise


CREATE TABLE categorie_competence (
    id_categorie      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code    VARCHAR(50)  NOT NULL UNIQUE,
    libelle VARCHAR(100) NOT NULL
);

INSERT INTO categorie_competence (code, libelle) VALUES
    ('LANGAGE', 'Langage de programmation'),
    ('FRAMEWORK', 'Framework'),
    ('CLOUD', 'Cloud et DevOps'),
    ('RESEAU', 'Reseau et securite'),
    ('BASE_DE_DONNEES', 'Base de donnees'),
    ('METHODOLOGIE', 'Methodologie'),
    ('OUTIL', 'Outil');

-- Postes

CREATE TABLE poste (
    id_poste       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    intitule VARCHAR(250) NOT NULL UNIQUE
);

-- Domaines de competence de l'entreprise (ex : bancaire, telecom)

CREATE TABLE domaine (
    id_domaine               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom              VARCHAR(2500) NOT NULL UNIQUE,
    annees_experience INT NOT NULL ,
    CONSTRAINT chk_domaine_annees_experience CHECK (annees_experience >= 0)
);


-- Catalogue des competences techniques

CREATE TABLE competence (
    id_competence           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom          VARCHAR(250) NOT NULL UNIQUE,
    id_categorie BIGINT NOT NULL,
    CONSTRAINT fk_competence_categorie FOREIGN KEY (id_categorie)
        REFERENCES categorie_competence (id_categorie)
);

CREATE INDEX idx_competence_categorie ON competence (id_categorie);


CREATE TABLE employe (
    id_employe        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom               VARCHAR(100) NOT NULL,
    prenom            VARCHAR(100) NOT NULL,
    id_poste          BIGINT NOT NULL,
    annees_experience INT NOT NULL,
    CONSTRAINT fk_employe_poste FOREIGN KEY (id_poste)
        REFERENCES poste (id_poste),
    CONSTRAINT chk_employe_annees_experience CHECK (annees_experience >= 0)
);

CREATE INDEX idx_employe_poste ON employe (id_poste);

-- Competences maitrisees par employe

CREATE TABLE employe_competence (
    id_employe      BIGINT NOT NULL,
    id_competence   BIGINT NOT NULL,
    niveau_maitrise INTEGER NOT NULL,
    CONSTRAINT pk_employe_competence PRIMARY KEY (id_employe, id_competence),
    CONSTRAINT fk_employe_competence_employe FOREIGN KEY (id_employe)
        REFERENCES employe (id_employe),
    CONSTRAINT fk_employe_competence_competence FOREIGN KEY (id_competence)
        REFERENCES competence (id_competence),
    CONSTRAINT chk_employe_competence_niveau CHECK (niveau_maitrise BETWEEN 1 AND 5)
);

CREATE INDEX idx_employe_competence_competence ON employe_competence (id_competence);

-- Certificats 
CREATE TABLE certificat (
    id_certificat   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_employe      BIGINT NOT NULL,
    nom             VARCHAR(150) NOT NULL,
    organisme       VARCHAR(100) NOT NULL,
    date_expiration DATE,
    CONSTRAINT fk_certificat_employe FOREIGN KEY (id_employe)
        REFERENCES employe (id_employe)
);

CREATE INDEX idx_certificat_employe ON certificat (id_employe);
CREATE INDEX idx_certificat_expiration ON certificat (date_expiration);



CREATE TABLE projet_reference (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom         VARCHAR(200) NOT NULL,
    id_employe  BIGINT NOT NULL,
    id_domaine  BIGINT NOT NULL,
    description TEXT,
    CONSTRAINT fk_projet_employe FOREIGN KEY (id_employe)
        REFERENCES employe (id_employe),
    CONSTRAINT fk_projet_reference_domaine FOREIGN KEY (id_domaine)
        REFERENCES domaine (id_domaine)
);

CREATE INDEX idx_projet_domaine ON projet_reference (id_domaine);
