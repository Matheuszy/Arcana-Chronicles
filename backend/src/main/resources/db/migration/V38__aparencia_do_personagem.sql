ALTER TABLE personagens
    ADD COLUMN idade VARCHAR(30),
    ADD COLUMN altura_m NUMERIC(4,2),
    ADD COLUMN peso_kg NUMERIC(6,2),
    ADD COLUMN olhos VARCHAR(40),
    ADD COLUMN pele VARCHAR(40),
    ADD COLUMN cabelo VARCHAR(40),
    ADD COLUMN descricao_aparencia TEXT,
    ADD CONSTRAINT ck_personagens_altura CHECK (altura_m IS NULL OR altura_m > 0),
    ADD CONSTRAINT ck_personagens_peso CHECK (peso_kg IS NULL OR peso_kg > 0);
