import { useCallback, useEffect, useRef, useState } from 'react';
import { tableService } from '../../../services/tableService';
import { Combat, CombatEntry } from '../../../types/combat';

const photoKey = (combatId: string, entry: CombatEntry) =>
  `${combatId}|${entry.personagemId ?? entry.id}|${entry.fotoAtualizadaEm ?? ''}`;

export function useTokenPhotos(tableId: string | undefined, combat: Combat | null) {
  const requests = useRef(new Map<string, Promise<string | null>>());
  const objectUrls = useRef(new Set<string>());
  const [loaded, setLoaded] = useState<Record<string, string | null>>({});

  const wanted = tableId && combat ? combat.participantes.filter((entry) => entry.fotoAtualizadaEm) : [];
  const signature = wanted.map((entry) => `${entry.id}=${photoKey(combat?.id ?? '', entry)}`).join(',');

  useEffect(() => {
    if (!tableId || !combat || wanted.length === 0) return;
    let active = true;
    wanted.forEach((entry) => {
      const key = photoKey(combat.id, entry);
      let request = requests.current.get(key);
      if (!request) {
        request = tableService
          .tokenPhoto(tableId, combat.id, entry.id)
          .then((blob) => {
            if (!blob) return null;
            const url = URL.createObjectURL(blob);
            objectUrls.current.add(url);
            return url;
          })
          .catch(() => {
            requests.current.delete(key);
            return null;
          });
        requests.current.set(key, request);
      }
      request.then((url) => {
        if (active) setLoaded((current) => (current[key] === url ? current : { ...current, [key]: url }));
      });
    });
    return () => {
      active = false;
    };
  }, [tableId, signature]);

  useEffect(() => {
    const urls = objectUrls.current;
    return () => {
      urls.forEach((url) => URL.revokeObjectURL(url));
      urls.clear();
    };
  }, []);

  return useCallback(
    (entry: CombatEntry): string | null =>
      combat && entry.fotoAtualizadaEm ? loaded[photoKey(combat.id, entry)] ?? null : null,
    [combat, loaded],
  );
}
