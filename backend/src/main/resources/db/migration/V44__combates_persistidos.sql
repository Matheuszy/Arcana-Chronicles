CREATE TABLE mesa_combates (
    id                   VARCHAR(36)  PRIMARY KEY,
    mesa_id              BIGINT       NOT NULL REFERENCES mesas(id) ON DELETE CASCADE,
    nome                 VARCHAR(255) NOT NULL,
    mestre_id            BIGINT       NOT NULL,
    fase                 VARCHAR(20)  NOT NULL,
    rodada               INTEGER      NOT NULL,
    indice_do_turno      INTEGER      NOT NULL,
    monstros_adicionados INTEGER      NOT NULL,
    criado_em            TIMESTAMPTZ  NOT NULL,
    atualizado_em        TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_mesa_combates_mesa ON mesa_combates (mesa_id);

CREATE TABLE mesa_combate_entradas (
    combate_id              VARCHAR(36)  NOT NULL REFERENCES mesa_combates(id) ON DELETE CASCADE,
    entrada_id              VARCHAR(40)  NOT NULL,
    sequencia               INTEGER      NOT NULL,
    posicao_na_ordem        INTEGER,
    tipo                    VARCHAR(20)  NOT NULL,
    controlador_id          BIGINT       NOT NULL,
    personagem_id           BIGINT,
    grupo                   VARCHAR(255),
    nome_jogador            VARCHAR(255) NOT NULL,
    nome_personagem         VARCHAR(255) NOT NULL,
    modificador_destreza    INTEGER      NOT NULL,
    bonus_iniciativa        INTEGER      NOT NULL,
    iniciativa_dados        VARCHAR(40),
    iniciativa_mantido      INTEGER,
    iniciativa_total        INTEGER,
    iniciativa_modo         VARCHAR(20),
    rerolagem_liberada      BOOLEAN      NOT NULL,
    aguardando_fim_do_turno BOOLEAN      NOT NULL,
    oculto                  BOOLEAN      NOT NULL,
    reacao_usada            BOOLEAN      NOT NULL,
    reacao_tipo             VARCHAR(30),
    reacao_descricao        VARCHAR(80),
    PRIMARY KEY (combate_id, entrada_id)
);
