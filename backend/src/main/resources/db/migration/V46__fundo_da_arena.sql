ALTER TABLE mesa_combates
    ADD COLUMN fundo_largura_px    INTEGER,
    ADD COLUMN fundo_altura_px     INTEGER,
    ADD COLUMN fundo_atualizado_em TIMESTAMPTZ,
    ADD COLUMN quadrado_px         INTEGER,
    ADD COLUMN deslocamento_x_px   INTEGER,
    ADD COLUMN deslocamento_y_px   INTEGER,
    ADD COLUMN linhas_visiveis     BOOLEAN;

CREATE TABLE arena_fundos (
    combate_id    VARCHAR(36) PRIMARY KEY REFERENCES mesa_combates(id) ON DELETE CASCADE,
    tipo          VARCHAR(20) NOT NULL,
    conteudo      BYTEA       NOT NULL,
    atualizado_em TIMESTAMPTZ NOT NULL
);
