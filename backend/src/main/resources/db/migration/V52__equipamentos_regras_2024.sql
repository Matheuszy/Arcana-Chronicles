ALTER TABLE catalogo_equipamentos
    ADD COLUMN maestria VARCHAR(20),
    ALTER COLUMN versao_regras SET DEFAULT 'SRD 5.2',
    ADD CONSTRAINT ck_catalogo_equipamentos_maestria
        CHECK (maestria IS NULL OR maestria IN ('Trespassar', 'Raspão', 'Ágil', 'Empurrar', 'Enfraquecer',
                                                'Lentidão', 'Derrubar', 'Atormentar'));

ALTER TABLE personagem_equipamentos
    ADD COLUMN maestria VARCHAR(20);

CREATE TEMPORARY TABLE removidos_do_catalogo (chave VARCHAR(60) PRIMARY KEY);

INSERT INTO removidos_do_catalogo (chave) VALUES
    ('abacus'), ('hourglass'), ('scale-merchants'), ('sealing-wax'), ('signet-ring'), ('clothes-common'),
    ('fishing-tackle'), ('chalk-1-piece'), ('mess-kit'), ('hammer'), ('hammer-sledge'), ('pick-miners'),
    ('piton'), ('rope-silk-50-feet'), ('soap'), ('whetstone'), ('spellbook'), ('totem');

UPDATE personagem_equipamentos SET catalogo_chave = NULL
 WHERE catalogo_chave = 'net' OR catalogo_chave IN (SELECT chave FROM removidos_do_catalogo);
UPDATE personagem_itens SET catalogo_chave = NULL
 WHERE catalogo_chave IN (SELECT chave FROM removidos_do_catalogo);
UPDATE personagem_itens_do_pacote SET catalogo_chave = NULL
 WHERE catalogo_chave IN (SELECT chave FROM removidos_do_catalogo);

DELETE FROM pacote_equipamento_itens;

DELETE FROM catalogo_equipamentos WHERE chave IN (SELECT chave FROM removidos_do_catalogo);

UPDATE catalogo_equipamentos
   SET categoria = 'EQUIPAMENTO_DE_AVENTURA', subcategoria = 'Equipamento de aventura', dano = NULL,
       tipo_dano = NULL, propriedades = NULL
 WHERE chave = 'net';

UPDATE catalogo_equipamentos SET dano = '1d10', propriedades = 'Pesada, alcance, duas mãos (exceto montado)'
 WHERE chave = 'lance';
UPDATE catalogo_equipamentos SET dano = '1d8', propriedades = 'Arremesso (6/18 m), versátil (1d10)'
 WHERE chave = 'trident';
UPDATE catalogo_equipamentos SET propriedades = 'Versátil (1d10)'
 WHERE chave = 'war-pick';

INSERT INTO catalogo_equipamentos (chave, nome, nome_busca, categoria, subcategoria, quantidade, preco_pc, peso_kg,
                                   dano, tipo_dano, propriedades) VALUES
    ('musket', 'Mosquete', 'mosquete', 'ARMA', 'Arma marcial à distância', 1, 50000, 5, '1d12', 'Perfurante',
     'Munição (12/36 m), recarga, duas mãos'),
    ('pistol', 'Pistola', 'pistola', 'ARMA', 'Arma marcial à distância', 1, 25000, 1.5, '1d10', 'Perfurante',
     'Munição (9/27 m), recarga');

INSERT INTO catalogo_equipamentos (chave, nome, nome_busca, categoria, subcategoria, quantidade, preco_pc, peso_kg)
VALUES
    ('map', 'Mapa', 'mapa', 'EQUIPAMENTO_DE_AVENTURA', 'Equipamento de aventura', 1, 100, 0),
    ('string', 'Barbante (3 m)', 'barbante (3 m)', 'EQUIPAMENTO_DE_AVENTURA', 'Equipamento de aventura', 1, 10, 0),
    ('firearm-bullets', 'Balas de arma de fogo', 'balas de arma de fogo', 'EQUIPAMENTO_DE_AVENTURA', 'Munição', 10,
     300, 1),
    ('spell-scroll-cantrip', 'Pergaminho de magia (truque)', 'pergaminho de magia (truque)',
     'EQUIPAMENTO_DE_AVENTURA', 'Equipamento de aventura', 1, 3000, 0),
    ('spell-scroll-level-1', 'Pergaminho de magia (nível 1)', 'pergaminho de magia (nivel 1)',
     'EQUIPAMENTO_DE_AVENTURA', 'Equipamento de aventura', 1, 5000, 0),
    ('dragonchess-set', 'Xadrez dos dragões', 'xadrez dos dragoes', 'FERRAMENTA', 'Jogo', 1, 100, 0),
    ('three-dragon-ante-set', 'Ante dos três dragões', 'ante dos tres dragoes', 'FERRAMENTA', 'Jogo', 1, 100, 0);

UPDATE catalogo_equipamentos AS c
   SET maestria = m.maestria
  FROM (VALUES
    ('club', 'Lentidão'), ('dagger', 'Ágil'), ('greatclub', 'Empurrar'), ('handaxe', 'Atormentar'),
    ('javelin', 'Lentidão'), ('light-hammer', 'Ágil'), ('mace', 'Enfraquecer'), ('quarterstaff', 'Derrubar'),
    ('sickle', 'Ágil'), ('spear', 'Enfraquecer'), ('dart', 'Atormentar'), ('crossbow-light', 'Lentidão'),
    ('shortbow', 'Atormentar'), ('sling', 'Lentidão'), ('battleaxe', 'Derrubar'), ('flail', 'Enfraquecer'),
    ('glaive', 'Raspão'), ('greataxe', 'Trespassar'), ('greatsword', 'Raspão'), ('halberd', 'Trespassar'),
    ('lance', 'Derrubar'), ('longsword', 'Enfraquecer'), ('maul', 'Derrubar'), ('morningstar', 'Enfraquecer'),
    ('pike', 'Empurrar'), ('rapier', 'Atormentar'), ('scimitar', 'Ágil'), ('shortsword', 'Atormentar'),
    ('trident', 'Derrubar'), ('warhammer', 'Empurrar'), ('war-pick', 'Enfraquecer'), ('whip', 'Lentidão'),
    ('blowgun', 'Atormentar'), ('crossbow-hand', 'Atormentar'), ('crossbow-heavy', 'Empurrar'),
    ('longbow', 'Lentidão'), ('musket', 'Lentidão'), ('pistol', 'Atormentar')
  ) AS m (chave, maestria)
 WHERE c.chave = m.chave;

UPDATE catalogo_equipamentos SET versao_regras = 'SRD 5.2';

UPDATE personagem_equipamentos AS e
   SET maestria = c.maestria
  FROM catalogo_equipamentos c
 WHERE e.catalogo_chave = c.chave
   AND c.maestria IS NOT NULL;

INSERT INTO pacote_equipamento_itens (pacote_chave, posicao, item, quantidade, peso_kg, catalogo_chave)
SELECT p.pacote, p.posicao, c.nome, p.quantidade, round(c.peso_kg / c.quantidade, 4), c.chave
  FROM (VALUES
    ('ASSALTANTE', 0, 'backpack', 1), ('ASSALTANTE', 1, 'ball-bearings-bag-of-1000', 1),
    ('ASSALTANTE', 2, 'bell', 1), ('ASSALTANTE', 3, 'candle', 10), ('ASSALTANTE', 4, 'crowbar', 1),
    ('ASSALTANTE', 5, 'lantern-hooded', 1), ('ASSALTANTE', 6, 'oil-flask', 7), ('ASSALTANTE', 7, 'rations-1-day', 5),
    ('ASSALTANTE', 8, 'rope-hempen-50-feet', 1), ('ASSALTANTE', 9, 'tinderbox', 1), ('ASSALTANTE', 10, 'waterskin', 1),
    ('DIPLOMATA', 0, 'chest', 1), ('DIPLOMATA', 1, 'clothes-fine', 1), ('DIPLOMATA', 2, 'ink-1-ounce-bottle', 1),
    ('DIPLOMATA', 3, 'ink-pen', 5), ('DIPLOMATA', 4, 'lamp', 1), ('DIPLOMATA', 5, 'case-map-or-scroll', 2),
    ('DIPLOMATA', 6, 'oil-flask', 4), ('DIPLOMATA', 7, 'paper-one-sheet', 5), ('DIPLOMATA', 8, 'parchment-one-sheet', 5),
    ('DIPLOMATA', 9, 'perfume-vial', 1), ('DIPLOMATA', 10, 'tinderbox', 1),
    ('AVENTUREIRO', 0, 'backpack', 1), ('AVENTUREIRO', 1, 'caltrops', 1), ('AVENTUREIRO', 2, 'crowbar', 1),
    ('AVENTUREIRO', 3, 'oil-flask', 2), ('AVENTUREIRO', 4, 'rations-1-day', 10),
    ('AVENTUREIRO', 5, 'rope-hempen-50-feet', 1), ('AVENTUREIRO', 6, 'tinderbox', 1), ('AVENTUREIRO', 7, 'torch', 10),
    ('AVENTUREIRO', 8, 'waterskin', 1),
    ('ARTISTA', 0, 'backpack', 1), ('ARTISTA', 1, 'bedroll', 1), ('ARTISTA', 2, 'bell', 1),
    ('ARTISTA', 3, 'lantern-bullseye', 1), ('ARTISTA', 4, 'clothes-costume', 3), ('ARTISTA', 5, 'mirror-steel', 1),
    ('ARTISTA', 6, 'oil-flask', 8), ('ARTISTA', 7, 'rations-1-day', 9), ('ARTISTA', 8, 'tinderbox', 1),
    ('ARTISTA', 9, 'waterskin', 1),
    ('EXPLORADOR', 0, 'backpack', 1), ('EXPLORADOR', 1, 'bedroll', 1), ('EXPLORADOR', 2, 'oil-flask', 2),
    ('EXPLORADOR', 3, 'rations-1-day', 10), ('EXPLORADOR', 4, 'rope-hempen-50-feet', 1),
    ('EXPLORADOR', 5, 'tinderbox', 1), ('EXPLORADOR', 6, 'torch', 10), ('EXPLORADOR', 7, 'waterskin', 1),
    ('SACERDOTE', 0, 'backpack', 1), ('SACERDOTE', 1, 'blanket', 1), ('SACERDOTE', 2, 'holy-water-flask', 1),
    ('SACERDOTE', 3, 'lamp', 1), ('SACERDOTE', 4, 'rations-1-day', 7), ('SACERDOTE', 5, 'robes', 1),
    ('SACERDOTE', 6, 'tinderbox', 1),
    ('ESTUDIOSO', 0, 'backpack', 1), ('ESTUDIOSO', 1, 'book', 1), ('ESTUDIOSO', 2, 'ink-1-ounce-bottle', 1),
    ('ESTUDIOSO', 3, 'ink-pen', 1), ('ESTUDIOSO', 4, 'lamp', 1), ('ESTUDIOSO', 5, 'oil-flask', 10),
    ('ESTUDIOSO', 6, 'parchment-one-sheet', 10), ('ESTUDIOSO', 7, 'tinderbox', 1)
  ) AS p (pacote, posicao, chave, quantidade)
  JOIN catalogo_equipamentos c ON c.chave = p.chave;
