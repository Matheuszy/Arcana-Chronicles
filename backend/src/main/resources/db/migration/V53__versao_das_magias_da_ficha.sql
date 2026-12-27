ALTER TABLE magias
    ADD COLUMN versao_regras VARCHAR(20);

UPDATE magias AS m
   SET versao_regras = c.versao_regras
  FROM catalogo_magias c
 WHERE m.catalog_key = c.chave
   AND m.name = c.nome
   AND m.level = c.nivel
   AND COALESCE(m.description, '') = COALESCE(c.descricao, '')
   AND COALESCE(m.school, '') = COALESCE(c.escola, '')
   AND COALESCE(m.casting_time, '') = COALESCE(c.tempo_conjuracao, '')
   AND COALESCE(m.spell_range, '') = COALESCE(c.alcance, '')
   AND COALESCE(m.components, '') = COALESCE(c.componentes, '')
   AND COALESCE(m.material, '') = COALESCE(c.material, '')
   AND COALESCE(m.duration, '') = COALESCE(c.duracao, '')
   AND m.concentration = c.concentracao
   AND m.ritual = c.ritual
   AND COALESCE(m.higher_levels, '') = COALESCE(c.niveis_superiores, '')
   AND COALESCE(m.classes, '') = COALESCE((SELECT string_agg(mc.classe, ', ' ORDER BY mc.classe)
                                             FROM catalogo_magia_classes mc
                                            WHERE mc.magia_chave = c.chave), '');
