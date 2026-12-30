CREATE TABLE journal_audit (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    date_action TIMESTAMPTZ  NOT NULL,
    auteur_id   UUID         NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    cible_id    UUID         NOT NULL,
    detail      VARCHAR(500)
);
