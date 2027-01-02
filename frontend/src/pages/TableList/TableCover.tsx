import { ChangeEvent, useEffect, useState } from 'react';
import { tableService } from '../../services/tableService';
import { useConfirm } from '../../components/ui/Confirm';
import { cropImage } from '../../utils/shrinkImage';

const COVER_CROP = { width: 800, height: 1200, maxBytes: 800 * 1024 };

export const prepareCover = (file: File) => cropImage(file, COVER_CROP);

interface TableCoverProps {
  tableId: string;
  tableName: string;
  updatedAt?: string | null;
  editable: boolean;
  onChanged: () => void;
}

export default function TableCover({ tableId, tableName, updatedAt, editable, onChanged }: TableCoverProps) {
  const confirm = useConfirm();
  const [url, setUrl] = useState<string | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoadFailed(false);
    if (!updatedAt) {
      setUrl(null);
      return;
    }
    let active = true;
    let objectUrl: string | null = null;
    tableService
      .cover(tableId)
      .then((cover) => {
        if (!active) return;
        objectUrl = cover ? URL.createObjectURL(cover) : null;
        setUrl(objectUrl);
      })
      .catch(() => {
        if (active) setLoadFailed(true);
      });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [tableId, updatedAt]);

  const choose = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setBusy(true);
    setError(null);
    try {
      await tableService.saveCover(tableId, await prepareCover(file));
      onChanged();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível salvar a capa.');
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    const confirmed = await confirm({
      title: 'Remover a capa?',
      message: `A capa da mesa "${tableName}" será apagada.`,
      confirmLabel: 'Remover',
      danger: true,
    });
    if (!confirmed) return;
    setBusy(true);
    setError(null);
    try {
      await tableService.removeCover(tableId);
      onChanged();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível remover a capa.');
    } finally {
      setBusy(false);
    }
  };

  if (!editable && !url) return null;

  return (
    <div className="table-cover">
      {url && (
        <div className="table-cover-frame">
          <img src={url} alt={`Capa da mesa ${tableName}`} />
        </div>
      )}
      {loadFailed && <p className="table-cover-note">Não foi possível carregar a capa.</p>}
      {editable && (
        <div className="table-cover-actions">
          <label className={`btn btn-ghost${busy ? ' is-disabled' : ''}`}>
            {busy ? 'Salvando...' : url ? 'Trocar capa' : 'Adicionar capa'}
            <input type="file" accept="image/*" className="table-cover-input" onChange={choose} disabled={busy} />
          </label>
          {url && (
            <button type="button" className="btn btn-danger" onClick={remove} disabled={busy}>
              Remover capa
            </button>
          )}
        </div>
      )}
      {error && (
        <p className="table-cover-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
