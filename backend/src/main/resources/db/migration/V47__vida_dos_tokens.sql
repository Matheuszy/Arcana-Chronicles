ALTER TABLE mesa_combate_entradas
    ADD COLUMN vida_atual   INTEGER,
    ADD COLUMN vida_maxima  INTEGER,
    ADD COLUMN vida_visivel BOOLEAN NOT NULL DEFAULT FALSE;
