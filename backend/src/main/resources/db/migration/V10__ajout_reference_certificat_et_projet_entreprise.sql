-- V9__Module : ajout reference certificat

--Ajout reference certificat
ALTER TABLE certificat ADD COLUMN document_certificat BYTEA NOT NULL;
ALTER TABLE certificat ADD COLUMN nom_document_original VARCHAR(255) NOT NULL;
ALTER TABLE certificat ADD COLUMN document_type VARCHAR(150) NOT NULL;
ALTER TABLE certificat ADD COLUMN reference_certificat VARCHAR(100);


--Ajout projet pour entreprise
CREATE TABLE projet_entreprise (
    id_projet_entreprise BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titre VARCHAR(255) NOT NULL,
    date_creation TIMESTAMP NOT NULL,
    id_domaine BIGINT NOT NULL,
    description TEXT,

    CONSTRAINT fk_projet_entreprise_domaine FOREIGN KEY(id_domaine) REFERENCES domaine(id_domaine)
);

CREATE TABLE projet_entreprise_employe (
    id_projet_entreprise BIGINT NOT NULL,
    id_employe BIGINT NOT NULL,

    PRIMARY KEY(id_projet_entreprise, id_employe),
    CONSTRAINT fk_pee_projet_entreprise FOREIGN KEY(id_projet_entreprise) REFERENCES projet_entreprise(id_projet_entreprise),
    CONSTRAINT fk_pee_employe FOREIGN KEY(id_employe) REFERENCES employe(id_employe)
);

CREATE INDEX idx_pee_employe ON projet_entreprise_employe(id_employe);