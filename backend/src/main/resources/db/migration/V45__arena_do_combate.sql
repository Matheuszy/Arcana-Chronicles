ALTER TABLE mesa_combates
    ADD COLUMN arena_largura       INTEGER      NOT NULL DEFAULT 20,
    ADD COLUMN arena_altura        INTEGER      NOT NULL DEFAULT 15,
    ADD COLUMN metros_por_quadrado NUMERIC(4,2) NOT NULL DEFAULT 1.5;

ALTER TABLE mesa_combate_entradas
    ADD COLUMN token_x INTEGER,
    ADD COLUMN token_y INTEGER,
    ADD COLUMN tamanho VARCHAR(20) NOT NULL DEFAULT 'MEDIO',
    ADD COLUMN categoria VARCHAR(20);
