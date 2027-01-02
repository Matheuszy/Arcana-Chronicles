import { useState } from 'react';
import Modal from '../../components/ui/Modal';

const REASON_LIMIT = 500;

interface ReasonDialogProps {
  title: string;
  warning: string;
  confirmLabel: string;
  onSubmit: (reason: string) => Promise<void>;
  onClose: () => void;
}

export default function ReasonDialog({ title, warning, confirmLabel, onSubmit, onClose }: ReasonDialogProps) {
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async () => {
    setBusy(true);
    setError(null);
    try {
      await onSubmit(reason.trim());
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível concluir a ação.');
      setBusy(false);
    }
  };

  return (
    <Modal
      title={title}
      size="sm"
      onClose={() => !busy && onClose()}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>
            Cancelar
          </button>
          <button type="button" className="btn btn-danger" onClick={submit} disabled={busy || !reason.trim()}>
            {busy ? 'Aguarde...' : confirmLabel}
          </button>
        </>
      }
    >
      <p className="panel-warning" role="note">
        {warning}
      </p>
      <div className="field">
        <label htmlFor="moderationReason">Motivo (fica na auditoria)</label>
        <textarea
          id="moderationReason"
          rows={3}
          maxLength={REASON_LIMIT}
          value={reason}
          onChange={(e) => setReason(e.target.value)}
        />
      </div>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
    </Modal>
  );
}
