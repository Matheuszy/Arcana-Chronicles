import { useEffect, useState } from 'react';
import { accountService } from '../../services/accountService';
import './ProfileAvatar.css';

export const PROFILE_PHOTO_CHANGED = 'arcana:foto-de-perfil';

export const announceProfilePhotoChange = (userId: number) =>
  window.dispatchEvent(new CustomEvent<number>(PROFILE_PHOTO_CHANGED, { detail: userId }));

interface ProfileAvatarProps {
  userId: number;
  name: string;
  photoUpdatedAt?: string | null;
  size?: 'sm' | 'md';
}

const initials = (name: string) =>
  name
    .trim()
    .split(/[\s_.-]+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((word) => word.charAt(0).toUpperCase())
    .join('') || '?';

export default function ProfileAvatar({ userId, name, photoUpdatedAt, size = 'md' }: ProfileAvatarProps) {
  const [url, setUrl] = useState<string | null>(null);
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    const onChange = (event: Event) => {
      if ((event as CustomEvent<number>).detail === userId) setRevision((value) => value + 1);
    };
    window.addEventListener(PROFILE_PHOTO_CHANGED, onChange);
    return () => window.removeEventListener(PROFILE_PHOTO_CHANGED, onChange);
  }, [userId]);

  useEffect(() => {
    if (photoUpdatedAt === null && revision === 0) {
      setUrl(null);
      return;
    }
    let active = true;
    let objectUrl: string | null = null;
    accountService
      .photo(userId)
      .then((photo) => {
        if (!active) return;
        objectUrl = photo ? URL.createObjectURL(photo) : null;
        setUrl(objectUrl);
      })
      .catch(() => {
        if (active) setUrl(null);
      });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [userId, photoUpdatedAt, revision]);

  return (
    <span className={`profile-avatar profile-avatar--${size}`} aria-hidden="true">
      {url ? <img src={url} alt="" /> : <span className="profile-avatar-initials">{initials(name)}</span>}
    </span>
  );
}
