import { FormEvent, useEffect, useState } from 'react';
import { CombatEntry, TokenHealth, healthTone } from '../../../types/combat';

export function HealthBar({ health }: { health: TokenHealth }) {
  return (
    <span className={`arena-token-health arena-token-health--${healthTone(health)}`} aria-hidden="true">
      <span className="arena-token-health-fill" style={{ width: `${health.percentual}%` }} />
    </span>
  );
}

export function healthNumbers(health: TokenHealth | null | undefined): string | null {
  if (!health || health.atual === null || health.maxima === null) return null;
  return `${health.atual}/${health.maxima}`;
}

interface HealthEditorProps {
  entry: CombatEntry;
  disabled: boolean;
  onSetHealth: (current: number) => void;
  onShowHealth: (visible: boolean) => void;
}

export function HealthEditor({ entry, disabled, onSetHealth, onShowHealth }: HealthEditorProps) {
  const health = entry.vida;
  const [amount, setAmount] = useState('');
  const [exact, setExact] = useState('');

  useEffect(() => {
    setExact(health?.atual != null ? String(health.atual) : '');
  }, [health?.atual]);

  if (!health || health.atual === null || health.maxima === null) {
    return <span className="muted">Esta ficha não tem vida máxima.</span>;
  }

  const current = health.atual;
  const amountValue = Number.parseInt(amount, 10);
  const validAmount = Number.isFinite(amountValue) && amountValue > 0;

  const apply = (sign: number) => {
    if (!validAmount) return;
    onSetHealth(current + sign * amountValue);
    setAmount('');
  };

  const submitExact = (e?: FormEvent) => {
    e?.preventDefault();
    const value = Number.parseInt(exact, 10);
    if (!Number.isFinite(value) || value === current) {
      setExact(String(current));
      return;
    }
    onSetHealth(value);
  };

  return (
    <div className="arena-health-editor" role="group" aria-label={`Vida de ${entry.nomePersonagem}`}>
      <form className="arena-health-exact" onSubmit={submitExact}>
        <label htmlFor="arena-health-current">❤ Vida</label>
        <input
          id="arena-health-current"
          type="number"
          inputMode="numeric"
          min={0}
          max={health.maxima}
          value={exact}
          disabled={disabled}
          onChange={(e) => setExact(e.target.value)}
          onBlur={() => submitExact()}
        />
        <span className="muted">/ {health.maxima}</span>
      </form>
      <div className="arena-health-change">
        <input
          type="number"
          inputMode="numeric"
          min={1}
          placeholder="Qtd."
          aria-label="Quantidade de dano ou cura"
          value={amount}
          disabled={disabled}
          onChange={(e) => setAmount(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              e.preventDefault();
              apply(-1);
            }
          }}
        />
        <button type="button" className="btn btn-ghost" disabled={disabled || !validAmount} onClick={() => apply(-1)}>
          − Dano
        </button>
        <button type="button" className="btn btn-ghost" disabled={disabled || !validAmount} onClick={() => apply(1)}>
          + Cura
        </button>
      </div>
      <label className="arena-health-visible">
        <input
          type="checkbox"
          checked={Boolean(entry.vidaVisivel)}
          disabled={disabled}
          onChange={(e) => onShowHealth(e.target.checked)}
        />
        Jogadores veem a barra
      </label>
    </div>
  );
}
