import { useState } from 'react';
import { CombatEntry, healthTone } from '../../../types/combat';

interface MonsterHealthPanelProps {
  entries: CombatEntry[];
  selectedId: string | null;
  disabled: boolean;
  onSetHealth: (entryId: string, current: number) => void;
  onShowHealth: (entryId: string, visible: boolean) => void;
  onLocate: (entryId: string) => void;
  onClose: () => void;
}

interface SheetGroup {
  key: string;
  label: string;
  entries: CombatEntry[];
}

function groupBySheet(entries: CombatEntry[]): SheetGroup[] {
  const groups = new Map<string, SheetGroup>();
  entries.forEach((entry) => {
    const key = entry.personagemId === null ? entry.id : String(entry.personagemId);
    const group = groups.get(key) ?? { key, label: entry.grupo ?? entry.nomePersonagem, entries: [] };
    group.entries.push(entry);
    groups.set(key, group);
  });
  return [...groups.values()];
}

function MonsterHealthRow({
  entry,
  selected,
  disabled,
  onSetHealth,
  onShowHealth,
  onLocate,
}: {
  entry: CombatEntry;
  selected: boolean;
  disabled: boolean;
  onSetHealth: (current: number) => void;
  onShowHealth: (visible: boolean) => void;
  onLocate: () => void;
}) {
  const [amount, setAmount] = useState('');
  const health = entry.vida;
  const amountValue = Number.parseInt(amount, 10);
  const validAmount = Number.isFinite(amountValue) && amountValue > 0;
  const numbers =
    health && health.atual !== null && health.maxima !== null ? { atual: health.atual, maxima: health.maxima } : null;
  const down = health != null && health.percentual <= 0;

  const apply = (sign: number) => {
    if (!validAmount || !numbers) return;
    onSetHealth(numbers.atual + sign * amountValue);
    setAmount('');
  };

  return (
    <li className={`monster-health-row ${selected ? 'is-selected' : ''} ${down ? 'is-down' : ''}`}>
      <div className="monster-health-head">
        <button type="button" className="monster-health-name" onClick={onLocate} title="Mostrar no mapa">
          {entry.nomePersonagem}
        </button>
        {entry.oculto && <span className="monster-health-tag">oculto</span>}
        {down && <span className="monster-health-tag monster-health-tag--down">caído</span>}
        {numbers && (
          <span className="monster-health-numbers">
            {numbers.atual}/{numbers.maxima}
          </span>
        )}
      </div>
      {health && numbers ? (
        <>
          <span className={`monster-health-bar monster-health-bar--${healthTone(health)}`} aria-hidden="true">
            <span className="monster-health-fill" style={{ width: `${health.percentual}%` }} />
          </span>
          <div className="monster-health-controls" role="group" aria-label={`Vida de ${entry.nomePersonagem}`}>
            <input
              type="number"
              inputMode="numeric"
              min={1}
              placeholder="Qtd."
              aria-label={`Dano ou cura em ${entry.nomePersonagem}`}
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
            <label className="monster-health-visible" title="Jogadores veem a barra">
              <input
                type="checkbox"
                checked={Boolean(entry.vidaVisivel)}
                disabled={disabled}
                onChange={(e) => onShowHealth(e.target.checked)}
              />
              <span aria-hidden="true">👁</span>
              <span className="ui-visually-hidden">Jogadores veem a barra de {entry.nomePersonagem}</span>
            </label>
          </div>
        </>
      ) : (
        <span className="muted monster-health-empty">A ficha não tem vida máxima.</span>
      )}
    </li>
  );
}

export default function MonsterHealthPanel({
  entries,
  selectedId,
  disabled,
  onSetHealth,
  onShowHealth,
  onLocate,
  onClose,
}: MonsterHealthPanelProps) {
  const groups = groupBySheet(entries);

  return (
    <aside className="monster-health" aria-label="Vida dos monstros">
      <header className="monster-health-title">
        <h3>❤ Vida dos monstros</h3>
        <button type="button" className="btn btn-ghost" onClick={onClose} aria-label="Esconder a vida dos monstros">
          ✕
        </button>
      </header>
      <p className="muted monster-health-hint">
        Só você vê este painel. Digite a quantidade e use Dano ou Cura; Enter aplica dano.
      </p>
      {groups.map((group) => (
        <section key={group.key} className="monster-health-group" aria-label={group.label}>
          <h4>
            {group.label}
            <span className="muted">
              {group.entries.length === 1
                ? ' · a ficha também muda esta barra'
                : ` · ${group.entries.length} tokens com vida própria`}
            </span>
          </h4>
          <ul>
            {group.entries.map((entry) => (
              <MonsterHealthRow
                key={entry.id}
                entry={entry}
                selected={entry.id === selectedId}
                disabled={disabled}
                onSetHealth={(current) => onSetHealth(entry.id, current)}
                onShowHealth={(visible) => onShowHealth(entry.id, visible)}
                onLocate={() => onLocate(entry.id)}
              />
            ))}
          </ul>
        </section>
      ))}
    </aside>
  );
}
