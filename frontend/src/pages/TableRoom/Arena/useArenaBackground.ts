import { useEffect, useState } from 'react';
import { tableService } from '../../../services/tableService';

export function useArenaBackground(
  tableId: string | undefined,
  combatId: string | undefined,
  updatedAt: string | undefined,
): string | null {
  const [url, setUrl] = useState<string | null>(null);

  useEffect(() => {
    setUrl(null);
    if (!tableId || !combatId || !updatedAt) return;
    let active = true;
    let objectUrl: string | null = null;
    tableService
      .arenaBackground(tableId, combatId)
      .then((image) => {
        if (!active || !image) return;
        objectUrl = URL.createObjectURL(image);
        setUrl(objectUrl);
      })
      .catch(() => {
        if (active) setUrl(null);
      });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [tableId, combatId, updatedAt]);

  return url;
}
