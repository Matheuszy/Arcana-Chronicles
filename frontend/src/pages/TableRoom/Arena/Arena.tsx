import {
  KeyboardEvent,
  MouseEvent,
  PointerEvent,
  ReactNode,
  useCallback,
  useEffect,
  useRef,
  useState,
} from 'react';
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
import { ReceivedPing } from '../useCombat';
import { useTokenPhotos } from './useTokenPhotos';
import {
  Cell,
  canPlace,
  cellsBetween,
  clampToArena,
  describeCell,
  formatMeters,
  initialsOf,
  positionOf,
  tokenSide,
} from './arenaGeometry';
import './Arena.css';

const BASE_CELL = 40;
const ZOOM_STEPS = [0.5, 0.75, 1, 1.25, 1.5, 2];
const NOTICE_DURATION_MS = 4000;
const PING_DURATION_MS = 3000;
const PING_COOLDOWN_MS = 1000;
const LONG_PRESS_MS = 500;
const LONG_PRESS_TOLERANCE_PX = 10;
const CLICK_GUARD_MS = 400;
const DESKTOP_QUERY = '(min-width: 861px)';
const REDUCED_MOTION_QUERY = '(prefers-reduced-motion: reduce)';

const ARROW_STEPS: Record<string, Cell> = {
  ArrowUp: { x: 0, y: -1 },
  ArrowDown: { x: 0, y: 1 },
  ArrowLeft: { x: -1, y: 0 },
  ArrowRight: { x: 1, y: 0 },
};

type Tool = 'MOVER' | 'REGUA' | 'MARCAR';

const TOOL_HINT: Record<Tool, string> = {
  MOVER: 'Selecione um token para mover. Alt + clique ou segurar o dedo num quadrado manda um marcador.',
  REGUA: 'Toque na origem e depois no destino para medir. Esc limpa a medida.',
  MARCAR: 'Toque num quadrado para mostrar a todos do combate onde olhar.',
};

interface DragState {
  entryId: string;
  pointerId: number;
  offset: Cell;
  origin: Cell;
  target: Cell;
  moved: boolean;
}

interface RulerState {
  from: Cell;
  to: Cell | null;
  fixed: boolean;
}

interface LongPressState {
  pointerId: number;
  clientX: number;
  clientY: number;
  timer: number;
}

export interface ArenaNotice {
  key: number;
  text: string;
}

interface ArenaProps {
  tableId: string | undefined;
  combats: Combat[];
  viewerId: string | null;
  isMaster: boolean;
  canSend: boolean;
  paused: boolean;
  chatOpen: boolean;
  chatUnread: number;
  notice: ArenaNotice | null;
  ping: ReceivedPing | null;
  onToggleChat: () => void;
  onClose: () => void;
  onMove: (combatId: string, entryId: string, x: number, y: number) => void;
  onConfigure: (combatId: string, arena: ArenaConfig) => void;
  onResize: (combatId: string, entryId: string, size: TokenSize) => void;
  onPing: (combatId: string, x: number, y: number) => void;
  renderActions: (combat: Combat) => ReactNode;
}

const sameCell = (a: Cell | null, b: Cell | null) => a !== null && b !== null && a.x === b.x && a.y === b.y;

const isMine = (entry: CombatEntry, viewerId: string | null) =>
  entry.tipo === 'JOGADOR' && String(entry.controladorId) === viewerId;

const cellCenter = (cell: Cell, size: number) => ({ x: (cell.x + 0.5) * size, y: (cell.y + 0.5) * size });

function describeToken(entry: CombatEntry, combat: Combat, viewerId: string | null): string {
  const position = positionOf(entry);
  const parts = [entry.nomePersonagem, TOKEN_CATEGORY_LABEL[entry.categoria]];
  if (position) parts.push(describeCell(position));
  if (entry.tamanho !== 'MEDIO') parts.push(TOKEN_SIZE_LABEL[entry.tamanho].toLowerCase());
  if (combat.turnoDe === entry.id) parts.push('turno atual');
  if (isMine(entry, viewerId)) parts.push('seu token');
  if (entry.oculto) parts.push('oculto para os jogadores');
  return parts.join(', ');
}

function TokenFace({ name, photo }: { name: string; photo: string | null }) {
  return photo ? <img src={photo} alt="" draggable={false} /> : <>{initialsOf(name)}</>;
}

function distanceLabel(from: Cell, to: Cell, metersPerCell: number): string {
  const cells = cellsBetween(from, to);
  return `${formatMeters(cells, metersPerCell)} · ${cells} ${cells === 1 ? 'quadrado' : 'quadrados'}`;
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
  tableId,
  combats,
  viewerId,
  isMaster,
  canSend,
  paused,
  chatOpen,
  chatUnread,
  notice,
  ping,
  onToggleChat,
  onClose,
  onMove,
  onConfigure,
  onResize,
  onPing,
  renderActions,
}: ArenaProps) {
  const [selectedCombatId, setSelectedCombatId] = useState<string | null>(null);
  const [zoomIndex, setZoomIndex] = useState(ZOOM_STEPS.indexOf(1));
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [drag, setDrag] = useState<DragState | null>(null);
  const [hover, setHover] = useState<Cell | null>(null);
  const [keyTarget, setKeyTarget] = useState<Cell | null>(null);
  const [tool, setTool] = useState<Tool>('MOVER');
  const [ruler, setRuler] = useState<RulerState | null>(null);
  const [pings, setPings] = useState<ReceivedPing[]>([]);
  const [announcement, setAnnouncement] = useState('');
  const [stripOpen, setStripOpen] = useState(true);
  const [actionsOpen, setActionsOpen] = useState(() => window.matchMedia(DESKTOP_QUERY).matches);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [visibleNotice, setVisibleNotice] = useState<string | null>(null);
  const clickGuardUntil = useRef(0);
  const longPress = useRef<LongPressState | null>(null);
  const lastPingAt = useRef(0);
  const boardRef = useRef<HTMLDivElement>(null);
  const viewportRef = useRef<HTMLDivElement>(null);
  const tokenRefs = useRef(new Map<string, HTMLButtonElement>());
  const pingTimers = useRef(new Set<number>());
  const lastTurn = useRef<string | null>(null);
  const lastPositions = useRef<{ combatId: string; positions: Map<string, string> } | null>(null);
  const staleNoticeKey = useRef(notice?.key);
  const stalePingKey = useRef(ping?.key);

  const combat = combats.find((c) => c.id === selectedCombatId) ?? combats[0] ?? null;
  const cell = Math.round(BASE_CELL * ZOOM_STEPS[zoomIndex]);
  const photoOf = useTokenPhotos(tableId, combat);
  const latest = useRef({ combat, cell });

  useEffect(() => {
    latest.current = { combat, cell };
  });

  const announce = useCallback((text: string) => {
    setAnnouncement((current) => (current === text ? `${text} ` : text));
  }, []);

  const scrollToEntry = useCallback((entryId: string | null | undefined, onlyIfHidden: boolean, smooth: boolean) => {
    const { combat: current, cell: size } = latest.current;
    const viewport = viewportRef.current;
    const board = boardRef.current;
    const entry = current?.participantes.find((e) => e.id === entryId);
    const position = entry ? positionOf(entry) : null;
    if (!viewport || !board || !entry || !position) return;
    const side = tokenSide(entry) * size;
    const left = board.offsetLeft + position.x * size;
    const top = board.offsetTop + position.y * size;
    const visible =
      left >= viewport.scrollLeft &&
      top >= viewport.scrollTop &&
      left + side <= viewport.scrollLeft + viewport.clientWidth &&
      top + side <= viewport.scrollTop + viewport.clientHeight;
    if (onlyIfHidden && visible) return;
    const reduced = window.matchMedia(REDUCED_MOTION_QUERY).matches;
    viewport.scrollTo({
      left: left + side / 2 - viewport.clientWidth / 2,
      top: top + side / 2 - viewport.clientHeight / 2,
      behavior: smooth && !reduced ? 'smooth' : 'auto',
    });
  }, []);

  const focusEntry = (entryId: string) => {
    scrollToEntry(entryId, false, true);
    tokenRefs.current.get(entryId)?.focus({ preventScroll: true });
  };

  useEffect(() => {
    if (!notice || notice.key === staleNoticeKey.current) return;
    setVisibleNotice(notice.text);
    const timer = window.setTimeout(() => setVisibleNotice(null), NOTICE_DURATION_MS);
    return () => window.clearTimeout(timer);
  }, [notice]);

  useEffect(() => {
    const timers = pingTimers.current;
    return () => {
      timers.forEach((timer) => window.clearTimeout(timer));
      timers.clear();
      if (longPress.current) window.clearTimeout(longPress.current.timer);
    };
  }, []);

  useEffect(() => {
    if (!ping || ping.key === stalePingKey.current) return;
    setPings((current) => [...current.filter((p) => p.key !== ping.key), ping]);
    const timer = window.setTimeout(() => {
      setPings((current) => current.filter((p) => p.key !== ping.key));
      pingTimers.current.delete(timer);
    }, PING_DURATION_MS);
    pingTimers.current.add(timer);
    if (ping.combateId === latest.current.combat?.id) {
      announce(`${ping.autor} marcou ${describeCell(ping)}.`);
    }
  }, [ping, announce]);

  const myEntry = combat?.participantes.find((entry) => isMine(entry, viewerId) && positionOf(entry) !== null) ?? null;
  const turnSignature = combat ? `${combat.id}:${combat.rodada}:${combat.turnoDe ?? ''}` : null;

  useEffect(() => {
    const previous = lastTurn.current;
    lastTurn.current = turnSignature;
    const current = latest.current.combat;
    if (!current || !turnSignature || previous === turnSignature) return;
    if (previous === null || !previous.startsWith(`${current.id}:`)) {
      const mine = current.participantes.find((entry) => isMine(entry, viewerId));
      scrollToEntry(mine?.id ?? current.turnoDe, false, false);
      return;
    }
    const name = currentTurnName(current);
    if (name) announce(`Vez de ${name}.`);
    scrollToEntry(current.turnoDe, true, true);
  }, [turnSignature, viewerId, scrollToEntry, announce]);

  useEffect(() => {
    if (!combat) {
      lastPositions.current = null;
      return;
    }
    const positions = new Map<string, string>();
    combat.participantes.forEach((entry) => {
      const position = positionOf(entry);
      if (position) positions.set(entry.id, `${position.x},${position.y}`);
    });
    const previous = lastPositions.current;
    lastPositions.current = { combatId: combat.id, positions };
    if (!previous || previous.combatId !== combat.id) return;
    const moved = combat.participantes.filter((entry) => {
      const before = previous.positions.get(entry.id);
      const now = positions.get(entry.id);
      return before !== undefined && now !== undefined && before !== now;
    });
    if (moved.length === 1) {
      const position = positionOf(moved[0]);
      if (position) announce(`${moved[0].nomePersonagem} foi para ${describeCell(position)}.`);
    } else if (moved.length > 1) {
      announce(`${moved.length} tokens mudaram de lugar.`);
    }
  }, [combat, announce]);

  const showNotice = (text: string) => {
    setVisibleNotice(text);
    window.setTimeout(() => setVisibleNotice((current) => (current === text ? null : current)), NOTICE_DURATION_MS);
  };

  const canMove = (entry: CombatEntry) =>
    combat !== null &&
    canSend &&
    !paused &&
    (isMaster ||
      (isMine(entry, viewerId) && combat.fase === 'EM_ANDAMENTO' && combat.turnoDe === entry.id));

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
  const turnEntry = entries.find((entry) => entry.id === combat.turnoDe) ?? null;

  const clearSelection = () => {
    setSelectedId(null);
    setKeyTarget(null);
    setHover(null);
  };

  const chooseTool = (next: Tool) => {
    setTool((current) => (current === next && next !== 'MOVER' ? 'MOVER' : next));
    clearSelection();
    setRuler(null);
  };

  const cellFromPointer = (clientX: number, clientY: number): Cell | null => {
    const board = boardRef.current;
    if (!board) return null;
    const rect = board.getBoundingClientRect();
    const pointed = { x: Math.floor((clientX - rect.left) / cell), y: Math.floor((clientY - rect.top) / cell) };
    return clampToArena(arena, pointed, 1);
  };

  const guardClick = (ms: number) => {
    clickGuardUntil.current = Date.now() + ms;
  };

  const clickGuarded = () => Date.now() < clickGuardUntil.current;

  const sendPing = (target: Cell) => {
    if (!canSend || paused) {
      showNotice(paused ? 'A mesa está pausada. A Arena fica congelada até o mestre retomar.' : 'Aguarde a conexão voltar para marcar.');
      return;
    }
    const now = Date.now();
    if (now - lastPingAt.current < PING_COOLDOWN_MS) {
      showNotice('Aguarde um instante para marcar de novo.');
      return;
    }
    lastPingAt.current = now;
    onPing(combat.id, target.x, target.y);
  };

  const requestMove = (entry: CombatEntry, target: Cell) => {
    const origin = positionOf(entry);
    if (sameCell(origin, target)) return;
    if (!canPlace(arena, combat.participantes, entry, target)) {
      showNotice('Esse espaço já está ocupado.');
      return;
    }
    onMove(combat.id, entry.id, target.x, target.y);
    clearSelection();
  };

  const cancelLongPress = () => {
    if (!longPress.current) return;
    window.clearTimeout(longPress.current.timer);
    longPress.current = null;
  };

  const startDrag = (event: PointerEvent<HTMLButtonElement>, entry: CombatEntry) => {
    if (tool !== 'MOVER' || event.altKey || !canMove(entry) || event.button !== 0) return;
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

  const handleBoardPointerDown = (event: PointerEvent<HTMLDivElement>) => {
    if (event.pointerType === 'mouse') return;
    const pointed = cellFromPointer(event.clientX, event.clientY);
    if (!pointed) return;
    cancelLongPress();
    longPress.current = {
      pointerId: event.pointerId,
      clientX: event.clientX,
      clientY: event.clientY,
      timer: window.setTimeout(() => {
        longPress.current = null;
        guardClick(60_000);
        setDrag(null);
        sendPing(pointed);
      }, LONG_PRESS_MS),
    };
  };

  const handlePointerMove = (event: PointerEvent<HTMLDivElement>) => {
    const press = longPress.current;
    if (
      press &&
      press.pointerId === event.pointerId &&
      Math.hypot(event.clientX - press.clientX, event.clientY - press.clientY) > LONG_PRESS_TOLERANCE_PX
    ) {
      cancelLongPress();
    }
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
    if (event.pointerType !== 'mouse') return;
    if (tool === 'REGUA') {
      if (ruler && !ruler.fixed && !sameCell(ruler.to, pointed)) setRuler({ ...ruler, to: pointed });
      return;
    }
    if (tool === 'MOVER' && selected && canMove(selected)) {
      const target = clampToArena(arena, pointed, tokenSide(selected));
      if (!sameCell(target, hover)) {
        setHover(target);
        setKeyTarget(null);
      }
    }
  };

  const handlePointerUp = (event: PointerEvent<HTMLDivElement>) => {
    if (longPress.current?.pointerId === event.pointerId) cancelLongPress();
    if (clickGuardUntil.current - Date.now() > CLICK_GUARD_MS) guardClick(CLICK_GUARD_MS);
    if (!drag || event.pointerId !== drag.pointerId) return;
    const entry = entries.find((e) => e.id === drag.entryId);
    if (drag.moved) {
      guardClick(CLICK_GUARD_MS);
      if (entry) requestMove(entry, drag.target);
    }
    setDrag(null);
  };

  const handleTokenClick = (event: MouseEvent<HTMLButtonElement>, entry: CombatEntry) => {
    if (tool !== 'MOVER' || event.altKey) return;
    event.stopPropagation();
    if (clickGuarded()) return;
    if (selectedId === entry.id) {
      clearSelection();
      return;
    }
    if (isMaster || canMove(entry)) {
      setSelectedId(entry.id);
      setKeyTarget(null);
      setHover(null);
    }
  };

  const handleBoardClick = (event: MouseEvent<HTMLDivElement>) => {
    if (clickGuarded()) return;
    const pointed = cellFromPointer(event.clientX, event.clientY);
    if (!pointed) return;
    if (event.altKey || tool === 'MARCAR') {
      sendPing(pointed);
      return;
    }
    if (tool === 'REGUA') {
      if (!ruler || ruler.fixed) {
        setRuler({ from: pointed, to: null, fixed: false });
        announce(`Origem da medida em ${describeCell(pointed)}.`);
        return;
      }
      setRuler({ from: ruler.from, to: pointed, fixed: true });
      announce(`Distância: ${distanceLabel(ruler.from, pointed, arena.metrosPorQuadrado)}.`);
      return;
    }
    if (!selected || !canMove(selected)) return;
    requestMove(selected, clampToArena(arena, pointed, tokenSide(selected)));
  };

  const handleTokenKeyDown = (event: KeyboardEvent<HTMLButtonElement>, entry: CombatEntry) => {
    if (selectedId !== entry.id || !canMove(entry)) return;
    const origin = positionOf(entry);
    if (!origin) return;
    const step = ARROW_STEPS[event.key];
    if (step) {
      event.preventDefault();
      const base = keyTarget ?? origin;
      const next = clampToArena(arena, { x: base.x + step.x, y: base.y + step.y }, tokenSide(entry));
      setKeyTarget(next);
      setHover(null);
      const blocked = canPlace(arena, combat.participantes, entry, next) ? '' : ', ocupado';
      announce(`Destino ${describeCell(next)}, ${formatMeters(cellsBetween(origin, next), arena.metrosPorQuadrado)}${blocked}.`);
      return;
    }
    if (event.key === 'Enter' && keyTarget) {
      event.preventDefault();
      requestMove(entry, keyTarget);
    }
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLElement>) => {
    if (event.key === 'Escape') {
      clearSelection();
      setDrag(null);
      setRuler(null);
    }
  };

  const movingEntry = drag ? entries.find((e) => e.id === drag.entryId) ?? null : selected;
  const preview: Cell | null = drag
    ? drag.moved
      ? drag.target
      : null
    : selected && canMove(selected)
      ? keyTarget ?? hover
      : null;
  const previewOrigin = movingEntry ? positionOf(movingEntry) : null;
  const previewValid =
    preview !== null && movingEntry !== null && canPlace(arena, combat.participantes, movingEntry, preview);
  const visiblePings = pings.filter((p) => p.combateId === combat.id);
  const rulerEnd = ruler ? ruler.to : null;
  const rulerText = ruler && rulerEnd ? distanceLabel(ruler.from, rulerEnd, arena.metrosPorQuadrado) : null;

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
                clearSelection();
                setRuler(null);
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
                  <TokenFace name={entry.nomePersonagem} photo={photoOf(entry)} />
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

      <div className="arena-toolbar">
        <div className="arena-tool-group" role="group" aria-label="Ferramenta da Arena">
          <button
            type="button"
            className={`btn btn-ghost ${tool === 'MOVER' ? 'is-active' : ''}`}
            aria-pressed={tool === 'MOVER'}
            onClick={() => chooseTool('MOVER')}
          >
            ✋ Mover
          </button>
          <button
            type="button"
            className={`btn btn-ghost ${tool === 'REGUA' ? 'is-active' : ''}`}
            aria-pressed={tool === 'REGUA'}
            onClick={() => chooseTool('REGUA')}
          >
            📏 Régua
          </button>
          <button
            type="button"
            className={`btn btn-ghost ${tool === 'MARCAR' ? 'is-active' : ''}`}
            aria-pressed={tool === 'MARCAR'}
            onClick={() => chooseTool('MARCAR')}
          >
            📍 Marcar
          </button>
        </div>
        <div className="arena-tool-group" role="group" aria-label="Ir para um token">
          <button
            type="button"
            className="btn btn-ghost"
            disabled={!turnEntry}
            onClick={() => turnEntry && focusEntry(turnEntry.id)}
          >
            ◎ Vez atual
          </button>
          {myEntry && (
            <button type="button" className="btn btn-ghost" onClick={() => focusEntry(myEntry.id)}>
              ★ Meu token
            </button>
          )}
        </div>
        <p className="arena-tool-hint muted">{rulerText && tool === 'REGUA' ? `📏 ${rulerText}` : TOOL_HINT[tool]}</p>
      </div>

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

      <div className="arena-viewport" ref={viewportRef}>
        <div
          ref={boardRef}
          className={`arena-board arena-board--${tool.toLowerCase()} ${drag ? 'is-dragging' : ''}`}
          style={{ width: arena.largura * cell, height: arena.altura * cell, ['--arena-cell' as string]: `${cell}px` }}
          onPointerDown={handleBoardPointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerCancel={() => {
            cancelLongPress();
            setDrag(null);
          }}
          onPointerLeave={() => {
            cancelLongPress();
            setHover(null);
          }}
          onContextMenu={(e) => {
            if (longPress.current || clickGuarded()) e.preventDefault();
          }}
          onClick={handleBoardClick}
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
            const mine = isMine(entry, viewerId);
            const classes = [
              'arena-token',
              `arena-token--${entry.categoria.toLowerCase()}`,
              combat.turnoDe === entry.id ? 'is-turn' : '',
              mine ? 'is-mine' : '',
              entry.oculto ? 'is-hidden' : '',
              selectedId === entry.id ? 'is-selected' : '',
              drag?.entryId === entry.id ? 'is-lifted' : '',
              tool === 'MOVER' && canMove(entry) ? 'is-movable' : '',
            ]
              .filter(Boolean)
              .join(' ');
            return (
              <button
                key={entry.id}
                ref={(node) => {
                  if (node) tokenRefs.current.set(entry.id, node);
                  else tokenRefs.current.delete(entry.id);
                }}
                type="button"
                className={classes}
                style={{ left: position.x * cell, top: position.y * cell, width: side * cell, height: side * cell }}
                aria-label={describeToken(entry, combat, viewerId)}
                aria-pressed={selectedId === entry.id}
                title={entry.nomePersonagem}
                onPointerDown={(e) => startDrag(e, entry)}
                onClick={(e) => handleTokenClick(e, entry)}
                onKeyDown={(e) => handleTokenKeyDown(e, entry)}
              >
                <span className="arena-token-face">
                  <TokenFace name={entry.nomePersonagem} photo={photoOf(entry)} />
                </span>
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

          {ruler && (
            <svg
              className="arena-ruler"
              width={arena.largura * cell}
              height={arena.altura * cell}
              aria-hidden="true"
            >
              <circle
                cx={cellCenter(ruler.from, cell).x}
                cy={cellCenter(ruler.from, cell).y}
                r={Math.max(4, cell * 0.14)}
              />
              {rulerEnd && (
                <>
                  <line
                    x1={cellCenter(ruler.from, cell).x}
                    y1={cellCenter(ruler.from, cell).y}
                    x2={cellCenter(rulerEnd, cell).x}
                    y2={cellCenter(rulerEnd, cell).y}
                  />
                  <circle
                    cx={cellCenter(rulerEnd, cell).x}
                    cy={cellCenter(rulerEnd, cell).y}
                    r={Math.max(4, cell * 0.14)}
                  />
                </>
              )}
            </svg>
          )}
          {ruler && rulerEnd && rulerText && (
            <span
              className="arena-ruler-label"
              style={{ left: cellCenter(rulerEnd, cell).x, top: rulerEnd.y * cell }}
              aria-hidden="true"
            >
              {rulerText}
            </span>
          )}

          {visiblePings.map((p) => (
            <div
              key={p.key}
              className="arena-ping"
              style={{ left: p.x * cell, top: p.y * cell, width: cell, height: cell }}
              aria-hidden="true"
            >
              <span className="arena-ping-ring" />
              <span className="arena-ping-ring arena-ping-ring--late" />
              <span className="arena-ping-label">{p.autor}</span>
            </div>
          ))}
        </div>
      </div>

      <p className="ui-visually-hidden" aria-live="polite" aria-atomic="true">
        {announcement}
      </p>

      {selected && (
        <div className="arena-selection" role="status">
          <strong>{selected.nomePersonagem}</strong>
          <span className="muted">
            {canMove(selected)
              ? 'Arraste, toque no quadrado de destino ou use as setas e Enter.'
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
          <button type="button" className="btn btn-ghost" onClick={clearSelection}>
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
