import { useEffect, useState } from 'react';
import { characterService } from '../../services/characterService';
import { CharacterKind } from '../../types/character';
import './CharacterAvatar.css';

interface CharacterAvatarProps {
  characterId?: string;
  name: string;
  kind: CharacterKind;
  photoUpdatedAt?: string | null;
}

const initials = (name: string) =>
  name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word.charAt(0).toUpperCase())
    .join('') || '?';

export default function CharacterAvatar({ characterId, name, kind, photoUpdatedAt }: CharacterAvatarProps) {
  const [url, setUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!characterId || !photoUpdatedAt) {
      setUrl(null);
      return;
    }
    let active = true;
    let objectUrl: string | null = null;
    characterService
      .photo(characterId)
      .then((photo) => {
        if (!active || !photo) return;
        objectUrl = URL.createObjectURL(photo);
        setUrl(objectUrl);
      })
      .catch(() => {
        if (active) setUrl(null);
      });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [characterId, photoUpdatedAt]);

  return (
    <span className="character-avatar" data-kind={kind} aria-hidden="true">
      {url ? <img src={url} alt="" /> : <span className="character-avatar-initials">{initials(name)}</span>}
    </span>
  );
}
