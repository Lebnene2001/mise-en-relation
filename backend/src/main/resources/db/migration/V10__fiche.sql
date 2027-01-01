CREATE TABLE fiche (
    utilisateur_id    UUID PRIMARY KEY REFERENCES utilisateur (id),
    quartier_id       UUID REFERENCES quartier (id),
    adresse           VARCHAR(200),
    telephone2        VARCHAR(20),
    type_client       VARCHAR(20),
    sexe              VARCHAR(10),
    langues           VARCHAR(60),
    experience        INT,
    presentation      VARCHAR(500),
    piece_type        VARCHAR(30),
    piece_numero      VARCHAR(40),
    urgence_nom       VARCHAR(100),
    urgence_telephone VARCHAR(20)
);
