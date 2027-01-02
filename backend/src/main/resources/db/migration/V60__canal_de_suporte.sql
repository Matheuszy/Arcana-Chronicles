CREATE TABLE suporte_chamados (
    id            BIGSERIAL PRIMARY KEY,
    autor_id      BIGINT       NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    categoria     VARCHAR(30)  NOT NULL,
    assunto       VARCHAR(120) NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    mesa_id       BIGINT       REFERENCES mesas(id) ON DELETE SET NULL,
    decisao_capa  VARCHAR(20),
    criado_em     TIMESTAMP    NOT NULL,
    atualizado_em TIMESTAMP    NOT NULL
);

CREATE INDEX idx_suporte_chamados_autor ON suporte_chamados (autor_id);
CREATE INDEX idx_suporte_chamados_status ON suporte_chamados (status);
CREATE INDEX idx_suporte_chamados_mesa ON suporte_chamados (mesa_id);

CREATE TABLE suporte_mensagens (
    id          BIGSERIAL PRIMARY KEY,
    chamado_id  BIGINT        NOT NULL REFERENCES suporte_chamados(id) ON DELETE CASCADE,
    autor_id    BIGINT        REFERENCES usuarios(id) ON DELETE SET NULL,
    do_suporte  BOOLEAN       NOT NULL,
    texto       VARCHAR(2000) NOT NULL,
    criada_em   TIMESTAMP     NOT NULL
);

CREATE INDEX idx_suporte_mensagens_chamado ON suporte_mensagens (chamado_id);

CREATE TABLE capa_denuncias (
    id                 BIGSERIAL PRIMARY KEY,
    mesa_id            BIGINT    NOT NULL REFERENCES mesas(id) ON DELETE CASCADE,
    denunciante_id     BIGINT    NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    capa_atualizada_em TIMESTAMP NOT NULL,
    criada_em          TIMESTAMP NOT NULL,
    CONSTRAINT uk_capa_denuncia_por_versao UNIQUE (mesa_id, denunciante_id, capa_atualizada_em)
);

ALTER TABLE mesa_capas
    ADD COLUMN oculta_por_denuncia BOOLEAN NOT NULL DEFAULT FALSE;
