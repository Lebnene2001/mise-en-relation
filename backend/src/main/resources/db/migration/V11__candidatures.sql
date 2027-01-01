CREATE TABLE candidature (
    mission_id     UUID        NOT NULL REFERENCES mission (id),
    travailleur_id UUID        NOT NULL REFERENCES utilisateur (id),
    date_candidature TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (mission_id, travailleur_id)   -- RG05 : une seule candidature
);
