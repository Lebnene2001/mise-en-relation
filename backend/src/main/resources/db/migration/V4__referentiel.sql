CREATE TABLE metier (
    id    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    nom   VARCHAR(60) NOT NULL,
    actif BOOLEAN     NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX metier_nom_unique ON metier (lower(nom));

CREATE TABLE quartier (
    id        UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    nom       VARCHAR(60) NOT NULL,
    actif     BOOLEAN     NOT NULL DEFAULT TRUE,
    latitude  DOUBLE PRECISION,   -- à renseigner avec des coordonnées vérifiées
    longitude DOUBLE PRECISION
);
CREATE UNIQUE INDEX quartier_nom_unique ON quartier (lower(nom));

INSERT INTO metier (nom) VALUES ('Ménage'), ('Gardiennage');
INSERT INTO quartier (nom) VALUES ('Plateau'), ('Yantala'), ('Lazaret'), ('Talladjé'),
    ('Boukoki'), ('Koira Kano'), ('Goudel'), ('Gamkalley');
