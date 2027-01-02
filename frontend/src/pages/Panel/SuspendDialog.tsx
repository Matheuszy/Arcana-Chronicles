import { useState } from 'react';
import Modal from '../../components/ui/Modal';
import Select from '../../components/ui/Select';
import { panelService } from '../../services/panelService';
import { PanelUser } from '../../types/panel';

type Duration = '1' | '7' | '30' | '90' | 'INDETERMINADO';

const DURATIONS: { value: Duration; label: string }[] = [
  { value: '1', label: '1 dia' },
  { value: '7', label: '7 dias' },
  { value: '30', label: '30 dias' },
  { value: '90', label: '90 dias' },
  { value: 'INDETERMINADO', label: 'Até reativar' },
];
const REASON_LIMIT = 500;

interface SuspendDialogProps {
  user: PanelUser;
  onClose: () => void;
  onDone: () => void;
}

export default function SuspendDialog({ user, onClose, onDone }: SuspendDialogProps) {
  const [reason, setReason] = useState('');
  const [duration, setDuration] = useState<Duration>('7');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async () => {
    setBusy(true);
    setError(null);
    try {
      await panelService.suspend(user.id, reason.trim(), duration === 'INDETERMINADO' ? null : Number(duration));
      onDone();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Não foi possível suspender a conta.');
      setBusy(false);
    }
  };

  return (
    <Modal
      title={`Suspender ${user.username}`}
      size="sm"
      onClose={() => !busy && onClose()}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>
            Cancelar
          </button>
          <button type="button" className="btn btn-danger" onClick={submit} disabled={busy || !reason.trim()}>
            {busy ? 'Suspendendo...' : 'Suspender conta'}
          </button>
        </>
      }
    >
      <p className="panel-note">
        A pessoa é desconectada na hora e, ao tentar entrar, vê o motivo e o prazo.
      </p>
      <Select label="Prazo" value={duration} options={DURATIONS} onChange={setDuration} />
      <div className="field">
        <label htmlFor="suspendReason">Motivo (a pessoa vai ver)</label>
        <textarea
          id="suspendReason"
          rows={3}
          maxLength={REASON_LIMIT}
          value={reason}
          onChange={(e) => setReason(e.target.value)}
          placeholder="Ex.: mensagens ofensivas no chat da mesa."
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
