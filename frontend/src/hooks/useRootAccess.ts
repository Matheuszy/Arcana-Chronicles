import { useEffect, useState } from 'react';
import { useSession } from '../context/SessionContext';
import { supportService } from '../services/supportService';

const knownAccess = new Map<number, boolean>();

export function useRootAccess(): boolean {
  const { userId, token } = useSession();
  const [isRoot, setIsRoot] = useState(() => (userId ? knownAccess.get(userId) ?? false : false));

  useEffect(() => {
    if (!userId || !token) {
      setIsRoot(false);
      return;
    }
    const known = knownAccess.get(userId);
    if (known !== undefined) {
      setIsRoot(known);
      return;
    }
    let active = true;
    supportService
      .hasPanelAccess()
      .then((access) => {
        knownAccess.set(userId, access);
        if (active) setIsRoot(access);
      })
      .catch(() => {
        if (active) setIsRoot(false);
      });
    return () => {
      active = false;
    };
  }, [userId, token]);

  return isRoot;
}
