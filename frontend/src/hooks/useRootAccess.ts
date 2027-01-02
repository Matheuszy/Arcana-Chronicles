import { useEffect, useState } from 'react';
import { useSession } from '../context/SessionContext';
import { supportService } from '../services/supportService';

export interface RootAccess {
  isRoot: boolean;
  checked: boolean;
}

const knownAccess = new Map<number, boolean>();

const fromCache = (userId: number | null): RootAccess => {
  const known = userId ? knownAccess.get(userId) : undefined;
  return { isRoot: known ?? false, checked: known !== undefined };
};

export function useRootAccess(): RootAccess {
  const { userId, token } = useSession();
  const [access, setAccess] = useState<RootAccess>(() => fromCache(userId));

  useEffect(() => {
    if (!userId || !token) {
      setAccess({ isRoot: false, checked: true });
      return;
    }
    const cached = fromCache(userId);
    if (cached.checked) {
      setAccess(cached);
      return;
    }
    let active = true;
    supportService
      .hasPanelAccess()
      .then((isRoot) => {
        knownAccess.set(userId, isRoot);
        if (active) setAccess({ isRoot, checked: true });
      })
      .catch(() => {
        if (active) setAccess({ isRoot: false, checked: true });
      });
    return () => {
      active = false;
    };
  }, [userId, token]);

  return access;
}
