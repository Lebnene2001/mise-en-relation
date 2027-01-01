ALTER TABLE mission
    ADD titre           VARCHAR(80)  NOT NULL DEFAULT '',
    ADD adresse         VARCHAR(200) NOT NULL DEFAULT '',
    ADD lieu            VARCHAR(20)  NOT NULL DEFAULT '',
    ADD langue          VARCHAR(20)  NOT NULL DEFAULT '',
    ADD experience_min  INT          NOT NULL DEFAULT 0,
    ADD materiel_fourni BOOLEAN      NOT NULL DEFAULT FALSE,
    ADD paiement        VARCHAR(20)  NOT NULL DEFAULT '';
