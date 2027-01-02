ALTER TABLE usuarios
    ADD COLUMN suspensa_em       TIMESTAMP,
    ADD COLUMN suspensa_ate      TIMESTAMP,
    ADD COLUMN suspensao_motivo  VARCHAR(500);
