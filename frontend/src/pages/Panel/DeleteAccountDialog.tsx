import { useState } from 'react';
import Modal from '../../components/ui/Modal';
import { panelService } from '../../services/panelService';
import { PanelUser } from '../../types/panel';

const REASON_LIMIT = 500;

interface DeleteAccountDialogProps {
  user: PanelUser;
  onClose: () => void;
  onDone: () => void;
}

export default function DeleteAccountDialog({ user, onClose, onDone }: DeleteAccountDialogProps) {
  const [reason, setReason] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const confirmed = confirmation.trim() === user.username;

  const submit = async () => {
    setBusy(true);
    setError(null);
    try {
      await panelService.deleteAccount(user.id, reason.trim(), confirmation.trim());
      onDone();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível excluir a conta.');
      setBusy(false);
    }
  };

  return (
    <Modal
      title={`Excluir ${user.username}`}
      size="sm"
      onClose={() => !busy && onClose()}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>
            Cancelar
          </button>
          <button
            type="button"
            className="btn btn-danger"
            onClick={submit}
            disabled={busy || !reason.trim() || !confirmed}
          >
            {busy ? 'Excluindo...' : 'Excluir para sempre'}
          </button>
        </>
      }
    >
      <p className="panel-warning" role="note">
        Isso apaga a conta, as {user.fichas} fichas e as {user.mesasComoMestre} mesas que {user.username} mestra.
        Não tem volta.
      </p>
      <div className="field">
        <label htmlFor="deleteReason">Motivo (fica na auditoria)</label>
        <textarea
          id="deleteReason"
          rows={3}
          maxLength={REASON_LIMIT}
          value={reason}
          onChange={(e) => setReason(e.target.value)}
        />
      </div>
      <div className="field">
        <label htmlFor="deleteConfirmation">
          Digite <strong>{user.username}</strong> para confirmar
        </label>
        <input
          id="deleteConfirmation"
          type="text"
          autoComplete="off"
          value={confirmation}
          onChange={(e) => setConfirmation(e.target.value)}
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
