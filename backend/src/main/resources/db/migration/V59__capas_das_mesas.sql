CREATE TABLE mesa_capas (
    mesa_id       BIGINT PRIMARY KEY REFERENCES mesas(id) ON DELETE CASCADE,
    tipo          VARCHAR(20) NOT NULL,
    conteudo      BYTEA       NOT NULL,
    largura_px    INTEGER     NOT NULL,
    altura_px     INTEGER     NOT NULL,
    atualizada_em TIMESTAMP   NOT NULL
);
