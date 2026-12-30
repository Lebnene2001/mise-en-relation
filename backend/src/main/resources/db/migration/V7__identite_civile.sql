CREATE TABLE identite_civile (
    utilisateur_id UUID PRIMARY KEY REFERENCES utilisateur (id),
    prenom VARCHAR(60) NOT NULL,
    nom    VARCHAR(60) NOT NULL
);
