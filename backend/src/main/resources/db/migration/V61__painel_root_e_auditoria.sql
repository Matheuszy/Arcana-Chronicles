ALTER TABLE usuarios ADD COLUMN criado_em TIMESTAMP;
ALTER TABLE usuarios ALTER COLUMN criado_em SET DEFAULT NOW();

CREATE TABLE painel_auditoria (
    id             BIGSERIAL PRIMARY KEY,
    root_id        BIGINT       REFERENCES usuarios(id) ON DELETE SET NULL,
    root_username  VARCHAR(100) NOT NULL,
    acao           VARCHAR(40)  NOT NULL,
    alvo_tipo      VARCHAR(20)  NOT NULL,
    alvo_id        BIGINT,
    alvo_descricao VARCHAR(200) NOT NULL,
    motivo         VARCHAR(500),
    criado_em      TIMESTAMP    NOT NULL
);

CREATE INDEX idx_painel_auditoria_criado_em ON painel_auditoria (criado_em DESC);
