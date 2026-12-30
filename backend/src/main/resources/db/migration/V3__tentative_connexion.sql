CREATE TABLE tentative_connexion (
    utilisateur_id  UUID        PRIMARY KEY REFERENCES utilisateur (id),
    essais          INT         NOT NULL,
    expiration      TIMESTAMPTZ NOT NULL
);
