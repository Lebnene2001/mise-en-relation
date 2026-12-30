CREATE TABLE profil_travailleur (
    utilisateur_id      UUID        PRIMARY KEY REFERENCES utilisateur (id),
    date_naissance      DATE        NOT NULL,
    quartier_id         UUID        NOT NULL REFERENCES quartier (id),
    statut_verification VARCHAR(20) NOT NULL
        CHECK (statut_verification IN ('NON_VERIFIE', 'VERIFIE', 'SUSPENDU'))
);
CREATE TABLE travailleur_metier (
    utilisateur_id UUID NOT NULL REFERENCES profil_travailleur (utilisateur_id),
    metier_id      UUID NOT NULL REFERENCES metier (id),
    PRIMARY KEY (utilisateur_id, metier_id)
);
CREATE TABLE disponibilite (
    utilisateur_id UUID     NOT NULL REFERENCES profil_travailleur (utilisateur_id),
    jour           SMALLINT NOT NULL CHECK (jour BETWEEN 1 AND 7),
    debut          TIME     NOT NULL,
    fin            TIME     NOT NULL CHECK (fin <> debut),
    PRIMARY KEY (utilisateur_id, jour, debut)
);
