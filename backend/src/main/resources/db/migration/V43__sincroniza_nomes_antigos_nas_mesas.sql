UPDATE mesa_participantes mp
SET display_name = u.username
FROM usuarios u
WHERE u.id = mp.user_id
  AND mp.display_name <> u.username;

UPDATE mesas m
SET master_name = u.username
FROM usuarios u
WHERE u.id = m.master_id
  AND m.master_name <> u.username;

UPDATE solicitacoes_entrada s
SET display_name = u.username
FROM usuarios u
WHERE u.id = s.user_id
  AND s.status = 'PENDENTE'
  AND s.display_name <> u.username;
