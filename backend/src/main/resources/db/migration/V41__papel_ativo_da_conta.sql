ALTER TABLE usuarios
    ADD COLUMN papel_ativo VARCHAR(20);

UPDATE usuarios SET papel_ativo = papel;

ALTER TABLE usuarios
    ALTER COLUMN papel_ativo SET NOT NULL,
    ALTER COLUMN papel_ativo SET DEFAULT 'JOGADOR',
    ADD CONSTRAINT chk_usuarios_papel_ativo CHECK (papel_ativo IN ('MESTRE', 'JOGADOR'));
