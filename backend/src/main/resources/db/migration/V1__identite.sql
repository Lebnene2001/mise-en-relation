-- Module identite : comptes et rôles
CREATE TABLE utilisateur (
    id                 UUID PRIMARY KEY,
    telephone          VARCHAR(20)  NOT NULL UNIQUE,   -- règle RG01
    code_secret_hache  VARCHAR(100),                   -- vide tant que non activé
    statut             VARCHAR(20)  NOT NULL
        CHECK (statut IN ('EN_ATTENTE', 'ACTIF', 'SUSPENDU'))
);

CREATE TABLE utilisateur_role (
    utilisateur_id  UUID         NOT NULL REFERENCES utilisateur (id),
    role            VARCHAR(20)  NOT NULL
        CHECK (role IN ('CLIENT', 'TRAVAILLEUR', 'RELAIS', 'ADMINISTRATEUR')),
    PRIMARY KEY (utilisateur_id, role)
);
