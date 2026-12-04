import { KeyboardEvent, PointerEvent, ReactNode, useEffect, useRef, useState } from 'react';
import Select from '../../../components/ui/Select';
import {
  ARENA_MAX_SIDE,
  ARENA_MIN_SIDE,
  ArenaConfig,
  Combat,
  CombatEntry,
  HIDDEN_TURN_LABEL,
  TOKEN_CATEGORY_LABEL,
  TOKEN_SIZES,
  TOKEN_SIZE_LABEL,
  TokenSize,
  currentTurnName,
} from '../../../types/combat';
import {
  Cell,
  canPlace,
  cellsBetween,
  clampToArena,
  formatMeters,
  initialsOf,
  positionOf,
  tokenSide,
} from './arenaGeometry';
import './Arena.css';

const BASE_CELL = 40;
const ZOOM_STEPS = [0.5, 0.75, 1, 1.25, 1.5, 2];
const NOTICE_DURATION_MS = 4000;
const DESKTOP_QUERY = '(min-width: 861px)';

interface DragState {
  entryId: string;
  pointerId: number;
  offset: Cell;
  origin: Cell;
  target: Cell;
  moved: boolean;
}

export interface ArenaNotice {
  key: number;
  text: string;
}

interface ArenaProps {
  combats: Combat[];
  viewerId: string | null;
  isMaster: boolean;
  canSend: boolean;
  paused: boolean;
  chatOpen: boolean;
  chatUnread: number;
  notice: ArenaNotice | null;
  onToggleChat: () => void;
  onClose: () => void;
  onMove: (combatId: string, entryId: string, x: number, y: number) => void;
  onConfigure: (combatId: string, arena: ArenaConfig) => void;
  onResize: (combatId: string, entryId: string, size: TokenSize) => void;
  renderActions: (combat: Combat) => ReactNode;
}

const sameCell = (a: Cell | null, b: Cell | null) => a !== null && b !== null && a.x === b.x && a.y === b.y;

function describeToken(entry: CombatEntry, combat: Combat, viewerId: string | null): string {
  const position = positionOf(entry);
  const parts = [entry.nomePersonagem, TOKEN_CATEGORY_LABEL[entry.categoria]];
  if (position) parts.push(`coluna ${position.x + 1}, linha ${position.y + 1}`);
  if (entry.tamanho !== 'MEDIO') parts.push(TOKEN_SIZE_LABEL[entry.tamanho].toLowerCase());
  if (combat.turnoDe === entry.id) parts.push('turno atual');
  if (entry.tipo === 'JOGADOR' && String(entry.controladorId) === viewerId) parts.push('seu token');
  if (entry.oculto) parts.push('oculto para os jogadores');
  return parts.join(', ');
}

function ArenaSettings({
  arena,
  disabled,
  onApply,
  onCancel,
}: {
  arena: ArenaConfig;
  disabled: boolean;
  onApply: (arena: ArenaConfig) => void;
  onCancel: () => void;
}) {
  const [largura, setLargura] = useState(String(arena.largura));
  const [altura, setAltura] = useState(String(arena.altura));
  const [metros, setMetros] = useState(String(arena.metrosPorQuadrado).replace('.', ','));
  const parsed = {
    largura: Number(largura),
    altura: Number(altura),
    metrosPorQuadrado: Number(metros.replace(',', '.')),
  };
  const sideValid = (value: number) => Number.isInteger(value) && value >= ARENA_MIN_SIDE && value <= ARENA_MAX_SIDE;
  const valid =
    sideValid(parsed.largura) &&
    sideValid(parsed.altura) &&
    parsed.metrosPorQuadrado >= 0.5 &&
    parsed.metrosPorQuadrado <= 10;

  return (
    <form
      className="arena-settings"
      onSubmit={(e) => {
        e.preventDefault();
        if (valid) onApply(parsed);
      }}
    >
      <div className="field">
        <label htmlFor="arena-largura">Largura (quadrados)</label>
        <input
          id="arena-largura"
          type="number"
          inputMode="numeric"
          min={ARENA_MIN_SIDE}
          max={ARENA_MAX_SIDE}
          value={largura}
          onChange={(e) => setLargura(e.target.value)}
        />
      </div>
      <div className="field">
        <label htmlFor="arena-altura">Altura (quadrados)</label>
        <input
          id="arena-altura"
          type="number"
          inputMode="numeric"
          min={ARENA_MIN_SIDE}
          max={ARENA_MAX_SIDE}
          value={altura}
          onChange={(e) => setAltura(e.target.value)}
        />
      </div>
      <div className="field">
        <label htmlFor="arena-metros">Metros por quadrado</label>
        <input
          id="arena-metros"
          type="text"
          inputMode="decimal"
          value={metros}
          onChange={(e) => setMetros(e.target.value)}
        />
      </div>
      <p className="muted arena-settings-hint">
        De {ARENA_MIN_SIDE} a {ARENA_MAX_SIDE} quadrados por lado. Tokens que ficarem de fora vão para o quadrado livre
        mais próximo.
      </p>
      <div className="arena-settings-actions">
        <button type="button" className="btn btn-ghost" onClick={onCancel}>
          Cancelar
        </button>
        <button type="submit" className="btn btn-primary" disabled={!valid || disabled}>
          Aplicar
        </button>
      </div>
    </form>
  );
}

export default function Arena({
  combats,
  viewerId,
  isMaster,
  canSend,
  paused,
  chatOpen,
  chatUnread,
  notice,
  onToggleChat,
  onClose,
  onMove,
  onConfigure,
  onResize,
  renderActions,
}: ArenaProps) {
  const [selectedCombatId, setSelectedCombatId] = useState<string | null>(null);
  const [zoomIndex, setZoomIndex] = useState(ZOOM_STEPS.indexOf(1));
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [drag, setDrag] = useState<DragState | null>(null);
  const [hover, setHover] = useState<Cell | null>(null);
  const [stripOpen, setStripOpen] = useState(true);
  const [actionsOpen, setActionsOpen] = useState(() => window.matchMedia(DESKTOP_QUERY).matches);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [visibleNotice, setVisibleNotice] = useState<string | null>(null);
  const suppressClick = useRef(false);
  const boardRef = useRef<HTMLDivElement>(null);

  const combat = combats.find((c) => c.id === selectedCombatId) ?? combats[0] ?? null;
  const cell = Math.round(BASE_CELL * ZOOM_STEPS[zoomIndex]);

  useEffect(() => {
    if (!notice) return;
    setVisibleNotice(notice.text);
    const timer = window.setTimeout(() => setVisibleNotice(null), NOTICE_DURATION_MS);
    return () => window.clearTimeout(timer);
  }, [notice]);

  const showNotice = (text: string) => {
    setVisibleNotice(text);
    window.setTimeout(() => setVisibleNotice((current) => (current === text ? null : current)), NOTICE_DURATION_MS);
  };

  const canMove = (entry: CombatEntry) =>
    combat !== null &&
    canSend &&
    !paused &&
    (isMaster ||
      (entry.tipo === 'JOGADOR' &&
        String(entry.controladorId) === viewerId &&
        combat.fase === 'EM_ANDAMENTO' &&
        combat.turnoDe === entry.id));

  const entries = combat ? combat.participantes.filter((entry) => positionOf(entry) !== null) : [];
  const selected = entries.find((entry) => entry.id === selectedId) ?? null;

  useEffect(() => {
    if (selected && !isMaster && !canMove(selected)) setSelectedId(null);
  });

  if (!combat) {
    return (
      <section className="arena card" aria-label="Arena">
        <p className="muted center">Nenhum combate na Arena agora.</p>
        <button type="button" className="btn btn-ghost" onClick={onClose}>
          Voltar para o chat
        </button>
      </section>
    );
  }

  const arena = combat.arena;
  const turnName = currentTurnName(combat);

  const cellFromPointer = (clientX: number, clientY: number): Cell | null => {
    const board = boardRef.current;
    if (!board) return null;
    const rect = board.getBoundingClientRect();
    return { x: Math.floor((clientX - rect.left) / cell), y: Math.floor((clientY - rect.top) / cell) };
  };

  const requestMove = (entry: CombatEntry, target: Cell) => {
    const origin = positionOf(entry);
    if (sameCell(origin, target)) return;
    if (!canPlace(arena, combat.participantes, entry, target)) {
      showNotice('Esse espaço já está ocupado.');
      return;
    }
    onMove(combat.id, entry.id, target.x, target.y);
    setSelectedId(null);
    setHover(null);
  };

  const startDrag = (event: PointerEvent<HTMLButtonElement>, entry: CombatEntry) => {
    if (!canMove(entry) || event.button !== 0) return;
    const origin = positionOf(entry);
    const pointed = cellFromPointer(event.clientX, event.clientY);
    if (!origin || !pointed) return;
    boardRef.current?.setPointerCapture(event.pointerId);
    setDrag({
      entryId: entry.id,
      pointerId: event.pointerId,
      offset: { x: pointed.x - origin.x, y: pointed.y - origin.y },
      origin,
      target: origin,
      moved: false,
    });
  };

  const handlePointerMove = (event: PointerEvent<HTMLDivElement>) => {
    const pointed = cellFromPointer(event.clientX, event.clientY);
    if (!pointed) return;
    if (drag && event.pointerId === drag.pointerId) {
      const entry = entries.find((e) => e.id === drag.entryId);
      if (!entry) return;
      const target = clampToArena(
        arena,
        { x: pointed.x - drag.offset.x, y: pointed.y - drag.offset.y },
        tokenSide(entry),
      );
      if (!sameCell(target, drag.target)) {
        setDrag({ ...drag, target, moved: drag.moved || !sameCell(target, drag.origin) });
      }
      return;
    }
    if (selected && event.pointerType === 'mouse' && canMove(selected)) {
      const target = clampToArena(arena, pointed, tokenSide(selected));
      if (!sameCell(target, hover)) setHover(target);
    }
  };

  const handlePointerUp = (event: PointerEvent<HTMLDivElement>) => {
    if (!drag || event.pointerId !== drag.pointerId) return;
    const entry = entries.find((e) => e.id === drag.entryId);
    if (drag.moved) {
      suppressClick.current = true;
      if (entry) requestMove(entry, drag.target);
    }
    setDrag(null);
  };

  const handleTokenClick = (entry: CombatEntry) => {
    if (suppressClick.current) {
      suppressClick.current = false;
      return;
    }
    if (selectedId === entry.id) {
      setSelectedId(null);
      setHover(null);
      return;
    }
    if (isMaster || canMove(entry)) setSelectedId(entry.id);
  };

  const handleBoardClick = (clientX: number, clientY: number) => {
    if (suppressClick.current) {
      suppressClick.current = false;
      return;
    }
    if (!selected || !canMove(selected)) return;
    const pointed = cellFromPointer(clientX, clientY);
    if (!pointed) return;
    requestMove(selected, clampToArena(arena, pointed, tokenSide(selected)));
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLElement>) => {
    if (event.key === 'Escape') {
      setSelectedId(null);
      setDrag(null);
      setHover(null);
    }
  };

  const movingEntry = drag ? entries.find((e) => e.id === drag.entryId) ?? null : selected;
  const preview: Cell | null = drag ? (drag.moved ? drag.target : null) : selected && canMove(selected) ? hover : null;
  const previewOrigin = movingEntry ? positionOf(movingEntry) : null;
  const previewValid =
    preview !== null && movingEntry !== null && canPlace(arena, combat.participantes, movingEntry, preview);

  return (
    <section
      className={`arena card ${paused ? 'arena--paused' : ''}`}
      aria-label={`Arena do combate ${combat.nome}`}
      onKeyDown={handleKeyDown}
    >
      <header className="arena-head">
        <div className="arena-title">
          <h2>{combat.nome}</h2>
          <small className="muted">
            {combat.fase === 'EM_ANDAMENTO' ? `Rodada ${combat.rodada}` : 'Rolando iniciativa'}
            {turnName && ` · vez de ${turnName}`}
          </small>
        </div>
        <div className="arena-tools">
          <div className="arena-zoom" role="group" aria-label="Zoom da Arena">
            <button
              type="button"
              className="btn btn-ghost"
              onClick={() => setZoomIndex((i) => Math.max(0, i - 1))}
              disabled={zoomIndex === 0}
              aria-label="Diminuir zoom"
            >
              −
            </button>
            <span className="arena-zoom-value">{Math.round(ZOOM_STEPS[zoomIndex] * 100)}%</span>
            <button
              type="button"
              className="btn btn-ghost"
              onClick={() => setZoomIndex((i) => Math.min(ZOOM_STEPS.length - 1, i + 1))}
              disabled={zoomIndex === ZOOM_STEPS.length - 1}
              aria-label="Aumentar zoom"
            >
              +
            </button>
          </div>
          {isMaster && (
            <button
              type="button"
              className="btn btn-ghost"
              aria-expanded={settingsOpen}
              onClick={() => setSettingsOpen((open) => !open)}
            >
              ⚙ Ajustar Arena
            </button>
          )}
          <button
            type="button"
            className="btn btn-ghost arena-chat-toggle"
            aria-expanded={chatOpen}
            onClick={onToggleChat}
          >
            💬 Chat
            {chatUnread > 0 && (
              <span className="arena-badge" aria-label={`${chatUnread} mensagens novas`}>
                {chatUnread}
              </span>
            )}
          </button>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Sair da Arena
          </button>
        </div>
      </header>

      {isMaster && combats.length > 1 && (
        <div className="combat-tabs arena-combat-tabs" role="tablist" aria-label="Arenas dos combates">
          {combats.map((c) => (
            <button
              key={c.id}
              type="button"
              role="tab"
              aria-selected={c.id === combat.id}
              className={`combat-tab ${c.id === combat.id ? 'combat-tab--active' : ''}`}
              onClick={() => {
                setSelectedCombatId(c.id);
                setSelectedId(null);
                setSettingsOpen(false);
              }}
            >
              <span className="combat-tab-name">{c.nome}</span>
              <small className="muted">{c.fase === 'EM_ANDAMENTO' ? `Rodada ${c.rodada}` : 'Rolando iniciativa'}</small>
            </button>
          ))}
        </div>
      )}

      <div className="arena-strip-wrap">
        <button
          type="button"
          className="btn btn-ghost arena-strip-toggle"
          aria-expanded={stripOpen}
          onClick={() => setStripOpen((open) => !open)}
        >
          Iniciativa {stripOpen ? '▴' : '▾'}
        </button>
        {stripOpen && (
          <ol className="arena-strip" aria-label="Ordem de iniciativa">
            {combat.turnoOculto && !combat.participantes.some((entry) => entry.id === combat.turnoDe) && (
              <li className="arena-strip-item is-turn">
                <span className="arena-mini arena-mini--monstro" aria-hidden="true">?</span>
                <span className="arena-strip-name">{HIDDEN_TURN_LABEL}</span>
              </li>
            )}
            {combat.participantes.map((entry) => (
              <li
                key={entry.id}
                className={`arena-strip-item ${combat.turnoDe === entry.id ? 'is-turn' : ''} ${entry.oculto ? 'is-hidden' : ''}`}
                aria-current={combat.turnoDe === entry.id ? 'step' : undefined}
              >
                <span className={`arena-mini arena-mini--${entry.categoria.toLowerCase()}`} aria-hidden="true">
                  {initialsOf(entry.nomePersonagem)}
                </span>
                <span className="arena-strip-name">{entry.nomePersonagem}</span>
                <span className="arena-strip-init">{entry.iniciativa ? entry.iniciativa.total : '—'}</span>
              </li>
            ))}
          </ol>
        )}
      </div>

      {settingsOpen && isMaster && (
        <ArenaSettings
          key={combat.id}
          arena={arena}
          disabled={!canSend || paused}
          onApply={(next) => {
            onConfigure(combat.id, next);
            setSettingsOpen(false);
          }}
          onCancel={() => setSettingsOpen(false)}
        />
      )}

      {paused && (
        <p className="arena-banner arena-banner--paused" role="status">
          A mesa está pausada. A Arena fica congelada até o mestre retomar.
        </p>
      )}
      {visibleNotice && (
        <p className="arena-banner arena-banner--notice" role="alert">
          {visibleNotice}
        </p>
      )}

      <div className="arena-viewport">
        <div
          ref={boardRef}
          className={`arena-board ${drag ? 'is-dragging' : ''}`}
          style={{ width: arena.largura * cell, height: arena.altura * cell, ['--arena-cell' as string]: `${cell}px` }}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerCancel={() => setDrag(null)}
          onPointerLeave={() => setHover(null)}
          onClick={(e) => handleBoardClick(e.clientX, e.clientY)}
        >
          {preview && movingEntry && (
            <div
              className={`arena-target ${previewValid ? 'is-valid' : 'is-invalid'}`}
              style={{
                left: preview.x * cell,
                top: preview.y * cell,
                width: tokenSide(movingEntry) * cell,
                height: tokenSide(movingEntry) * cell,
              }}
              aria-hidden="true"
            >
              {previewOrigin && (
                <span className="arena-distance">
                  {formatMeters(cellsBetween(previewOrigin, preview), arena.metrosPorQuadrado)}
                </span>
              )}
            </div>
          )}

          {entries.map((entry) => {
            const position = positionOf(entry);
            if (!position) return null;
            const side = tokenSide(entry);
            const mine = entry.tipo === 'JOGADOR' && String(entry.controladorId) === viewerId;
            const classes = [
              'arena-token',
              `arena-token--${entry.categoria.toLowerCase()}`,
              combat.turnoDe === entry.id ? 'is-turn' : '',
              mine ? 'is-mine' : '',
              entry.oculto ? 'is-hidden' : '',
              selectedId === entry.id ? 'is-selected' : '',
              drag?.entryId === entry.id ? 'is-lifted' : '',
              canMove(entry) ? 'is-movable' : '',
            ]
              .filter(Boolean)
              .join(' ');
            return (
              <button
                key={entry.id}
                type="button"
                className={classes}
                style={{ left: position.x * cell, top: position.y * cell, width: side * cell, height: side * cell }}
                aria-label={describeToken(entry, combat, viewerId)}
                aria-pressed={selectedId === entry.id}
                title={entry.nomePersonagem}
                onPointerDown={(e) => startDrag(e, entry)}
                onClick={(e) => {
                  e.stopPropagation();
                  handleTokenClick(entry);
                }}
              >
                <span className="arena-token-face">{initialsOf(entry.nomePersonagem)}</span>
                {mine && (
                  <span className="arena-token-mark" aria-hidden="true">
                    ★
                  </span>
                )}
                {entry.oculto && (
                  <span className="arena-token-eye" aria-hidden="true">
                    👁
                  </span>
                )}
              </button>
            );
          })}
        </div>
      </div>

      {selected && (
        <div className="arena-selection" role="status">
          <strong>{selected.nomePersonagem}</strong>
          <span className="muted">
            {canMove(selected)
              ? 'Arraste o token ou toque no quadrado de destino.'
              : 'A mesa precisa estar conectada e em andamento para mover.'}
          </span>
          {isMaster && (
            <div className="arena-size">
              <Select
                label="Tamanho"
                value={selected.tamanho}
                disabled={!canSend || paused}
                options={TOKEN_SIZES.map((size) => ({ value: size, label: TOKEN_SIZE_LABEL[size] }))}
                onChange={(size) => onResize(combat.id, selected.id, size)}
              />
            </div>
          )}
          <button type="button" className="btn btn-ghost" onClick={() => setSelectedId(null)}>
            Cancelar
          </button>
        </div>
      )}

      <div className="arena-actions">
        <button
          type="button"
          className="btn btn-ghost arena-actions-toggle"
          aria-expanded={actionsOpen}
          onClick={() => setActionsOpen((open) => !open)}
        >
          Ações do combate {actionsOpen ? '▴' : '▾'}
        </button>
        {actionsOpen && renderActions(combat)}
      </div>
    </section>
  );
}
