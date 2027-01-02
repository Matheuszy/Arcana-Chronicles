import { useCallback, useEffect, useState } from 'react';
import { supportService } from '../services/supportService';
import { usePolling } from './usePolling';

const OPEN_TICKETS_INTERVAL_MS = 60_000;

export function useOpenTicketCount(enabled: boolean): number {
  const [count, setCount] = useState(0);

  const refresh = useCallback(() => {
    supportService
      .openCount()
      .then(setCount)
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    if (enabled) refresh();
    else setCount(0);
  }, [enabled, refresh]);

  usePolling(refresh, enabled, OPEN_TICKETS_INTERVAL_MS);

  return count;
}
