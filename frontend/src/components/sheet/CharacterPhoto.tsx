import { ChangeEvent, useEffect, useState } from 'react';
import { useConfirm } from '../ui/Confirm';
import { shrinkImage } from '../../utils/shrinkImage';
import './CharacterPhoto.css';

const PHOTO_SHRINK = { maxSide: 512, maxBytes: 200 * 1024, background: '#f0e6d0' };

type PhotoStatus = 'loading' | 'ready' | 'error';

interface CharacterPhotoProps {
  name: string;
  load: () => Promise<Blob | null>;
  onSave?: (photo: Blob) => Promise<void>;
  onRemove?: () => Promise<void>;
  variant?: 'form' | 'paper';
  hint?: string | null;
}

export default function CharacterPhoto({
  name,
  load,
  onSave,
  onRemove,
  variant = 'form',
  hint = 'A foto é opcional.',
}: CharacterPhotoProps) {
  const confirm = useConfirm();
  const [photo, setPhoto] = useState<Blob | null>(null);
  const [url, setUrl] = useState<string | null>(null);
  const [status, setStatus] = useState<PhotoStatus>('loading');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const editable = Boolean(onSave);
  const label = name.trim() || 'este personagem';

  useEffect(() => {
    let active = true;
    setStatus('loading');
    load()
      .then((loaded) => {
        if (!active) return;
        setPhoto(loaded);
        setStatus('ready');
      })
      .catch(() => {
        if (active) setStatus('error');
      });
    return () => {
      active = false;
    };
  }, [load]);

  useEffect(() => {
    if (!photo) {
      setUrl(null);
      return;
    }
    const objectUrl = URL.createObjectURL(photo);
    setUrl(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [photo]);

  const choose = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file || !onSave) return;
    setBusy(true);
    setError(null);
    try {
      const shrunk = await shrinkImage(file, PHOTO_SHRINK);
      await onSave(shrunk);
      setPhoto(shrunk);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível salvar a foto.');
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    if (!onRemove) return;
    const confirmed = await confirm({
      title: 'Remover a foto?',
      message: `A foto de ${label} será apagada.`,
      confirmLabel: 'Remover',
      danger: true,
    });
    if (!confirmed) return;
    setBusy(true);
    setError(null);
    try {
      await onRemove();
      setPhoto(null);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível remover a foto.');
    } finally {
      setBusy(false);
    }
  };

  if (!editable && (status === 'loading' || (status === 'ready' && !url))) return null;

  const emptyLabel = status === 'loading' ? 'Carregando...' : status === 'error' ? 'Foto indisponível' : 'Sem foto';
  const inputDisabled = busy || status !== 'ready';

  return (
    <div className={`character-photo character-photo-${variant}`}>
      <div className="character-photo-frame" aria-busy={status === 'loading' || busy}>
        {url ? (
          <img src={url} alt={`Foto de ${label}`} />
        ) : (
          <span className="character-photo-empty">{emptyLabel}</span>
        )}
      </div>
      {editable && (
        <div className="character-photo-actions">
          <label className={`btn btn-ghost${inputDisabled ? ' is-disabled' : ''}`}>
            {busy ? 'Salvando...' : url ? 'Trocar foto' : 'Escolher foto'}
            <input
              type="file"
              accept="image/*"
              className="character-photo-input"
              onChange={choose}
              disabled={inputDisabled}
            />
          </label>
          {url && onRemove && (
            <button type="button" className="btn btn-danger" onClick={remove} disabled={busy}>
              Remover
            </button>
          )}
          {hint && <p className="character-photo-hint">{hint}</p>}
        </div>
      )}
      {status === 'error' && (
        <p className={editable ? 'character-photo-error' : 'character-photo-hint'} role={editable ? 'alert' : undefined}>
          Não foi possível carregar a foto.
        </p>
      )}
      {error && (
        <p className="character-photo-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
