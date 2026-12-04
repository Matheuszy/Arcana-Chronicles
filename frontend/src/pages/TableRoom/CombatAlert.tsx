import { ReactNode, useEffect } from 'react';
import { CrossedSwordsIcon, TorchIcon } from '../../components/ui/Icons';

export type CombatAlertKind = 'turn' | 'arrival' | 'start';

export interface CombatAlertAction {
  label: string;
  onClick: () => void;
}

interface CombatAlertProps {
  kind: CombatAlertKind;
  title: string;
  detail: ReactNode;
  action?: CombatAlertAction;
  onClose: () => void;
}

const VISIBLE_MS = 3000;
const VISIBLE_WITH_ACTION_MS = 6000;
const VIBRATION_PATTERN = [200, 100, 200];

function vibrate(): void {
  if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    navigator.vibrate(VIBRATION_PATTERN);
  }
}

export default function CombatAlert({ kind, title, detail, action, onClose }: CombatAlertProps) {
  const hasAction = action !== undefined;

  useEffect(() => {
    if (kind !== 'arrival') vibrate();
    const timeout = window.setTimeout(onClose, hasAction ? VISIBLE_WITH_ACTION_MS : VISIBLE_MS);
    return () => window.clearTimeout(timeout);
  }, [kind, hasAction, onClose]);

  const Icon = kind === 'turn' ? TorchIcon : CrossedSwordsIcon;

  return (
    <div className="turn-alert" role="alert" aria-live="assertive">
      <div className={`turn-alert-card turn-alert-card--${kind} ${hasAction ? 'turn-alert-card--action' : ''}`}>
        <Icon className="turn-alert-torch" />
        <p className="turn-alert-title">{title}</p>
        <p className="turn-alert-detail">{detail}</p>
        {action && (
          <div className="turn-alert-actions">
            <button type="button" className="btn btn-primary" onClick={action.onClick}>
              {action.label}
            </button>
            <button type="button" className="btn btn-ghost" onClick={onClose}>
              Agora não
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
