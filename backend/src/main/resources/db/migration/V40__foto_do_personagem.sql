CREATE TABLE personagem_fotos (
    personagem_id BIGINT PRIMARY KEY REFERENCES personagens(id) ON DELETE CASCADE,
    tipo VARCHAR(20) NOT NULL,
    conteudo BYTEA NOT NULL,
    atualizada_em TIMESTAMP NOT NULL DEFAULT NOW()
);
