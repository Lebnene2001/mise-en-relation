CREATE TABLE mission (
    id          UUID         PRIMARY KEY,
    client_id   UUID         NOT NULL REFERENCES utilisateur (id),
    metier_id   UUID         NOT NULL REFERENCES metier (id),
    quartier_id UUID         NOT NULL REFERENCES quartier (id),
    debut       TIMESTAMP    NOT NULL,
    fin         TIMESTAMP    NOT NULL CHECK (fin > debut),
    montant     BIGINT       NOT NULL CHECK (montant > 0),
    description VARCHAR(500) NOT NULL,
    etat        VARCHAR(20)  NOT NULL
);
CREATE TABLE historique_statut (
    mission_id UUID        NOT NULL REFERENCES mission (id),
    ancien     VARCHAR(20) NOT NULL,
    nouveau    VARCHAR(20) NOT NULL,
    auteur_id  UUID        NOT NULL,
    motif      VARCHAR(500),
    date_action TIMESTAMPTZ NOT NULL DEFAULT now()
);
