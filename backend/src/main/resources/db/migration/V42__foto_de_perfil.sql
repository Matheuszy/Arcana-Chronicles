CREATE TABLE usuario_fotos (
    usuario_id BIGINT PRIMARY KEY REFERENCES usuarios(id) ON DELETE CASCADE,
    tipo VARCHAR(20) NOT NULL,
    conteudo BYTEA NOT NULL,
    atualizada_em TIMESTAMP NOT NULL DEFAULT NOW()
);
