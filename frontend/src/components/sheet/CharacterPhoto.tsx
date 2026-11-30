import { ChangeEvent, useEffect, useState } from 'react';
import { useConfirm } from '../ui/Confirm';
import './CharacterPhoto.css';

const MAX_PHOTO_SIDE = 512;
const MAX_PHOTO_BYTES = 200 * 1024;
const QUALITY_STEPS = [0.85, 0.7, 0.55];
const PHOTO_BACKGROUND = '#f0e6d0';

const toBlob = (canvas: HTMLCanvasElement, type: string, quality: number) =>
  new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, type, quality));

export async function shrinkPhoto(file: File): Promise<Blob> {
  if (!file.type.startsWith('image/')) {
    throw new Error('Escolha um arquivo de imagem.');
  }
  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file);
  } catch {
    throw new Error('Não foi possível ler esta imagem. Tente uma em JPEG, PNG ou WebP.');
  }
  const scale = Math.min(1, MAX_PHOTO_SIDE / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));
  const context = canvas.getContext('2d');
  if (!context) {
    bitmap.close();
    throw new Error('Seu navegador não conseguiu preparar a foto.');
  }
  context.fillStyle = PHOTO_BACKGROUND;
  context.fillRect(0, 0, canvas.width, canvas.height);
  context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  for (const quality of QUALITY_STEPS) {
    const webp = await toBlob(canvas, 'image/webp', quality);
    const photo = webp?.type === 'image/webp' ? webp : await toBlob(canvas, 'image/jpeg', quality);
    if (photo && photo.size <= MAX_PHOTO_BYTES) return photo;
  }
  throw new Error('A imagem continuou grande demais mesmo reduzida. Tente outra.');
}

type PhotoStatus = 'loading' | 'ready' | 'error';

interface CharacterPhotoProps {
  name: string;
  load: () => Promise<Blob | null>;
  onSave?: (photo: Blob) => Promise<void>;
  onRemove?: () => Promise<void>;
  variant?: 'form' | 'paper';
  hint?: string;
}

export default function CharacterPhoto({
  name,
  load,
  onSave,
  onRemove,
  variant = 'form',
  hint = 'A foto é reduzida para até 512 px e salva na hora.',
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
      const shrunk = await shrinkPhoto(file);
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
          <p className="character-photo-hint">{hint}</p>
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
