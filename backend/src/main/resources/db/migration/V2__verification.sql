CREATE TABLE verification (
    telephone        VARCHAR(20)  PRIMARY KEY,
    code_hache       VARCHAR(100) NOT NULL,
    expiration       TIMESTAMPTZ  NOT NULL,
    essais_restants  INT          NOT NULL
);
