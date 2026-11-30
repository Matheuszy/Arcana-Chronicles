import { useCallback, useEffect, useState } from 'react';
import { LATEST_RELEASE, RELEASE_NOTES } from '../../releaseNotes';
import { releaseNotesService } from '../../services/releaseNotesService';
import Book from './Book';

interface ReleaseNotesGateProps {
  userId: number;
  paused: boolean;
}

export default function ReleaseNotesGate({ userId, paused }: ReleaseNotesGateProps) {
  const [pending, setPending] = useState(false);

  useEffect(() => {
    let active = true;
    releaseNotesService
      .lastSeen()
      .then((version) => {
        if (active) setPending(version !== LATEST_RELEASE.version);
      })
      .catch(() => undefined);
    return () => {
      active = false;
    };
  }, [userId]);

  const visible = pending && !paused;

  const close = useCallback(() => {
    setPending(false);
    releaseNotesService.markSeen(LATEST_RELEASE.version).catch(() => undefined);
  }, []);

  if (!visible) return null;

  return <Book notes={LATEST_RELEASE} volume={RELEASE_NOTES.length} closeLabel="Entendido, parceiro!" onClose={close} />;
}
