import {
  KeyboardEvent,
  MouseEvent,
  PointerEvent,
  ReactNode,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import Select from '../../../components/ui/Select';
import { useConfirm } from '../../../components/ui/Confirm';
import { tableService } from '../../../services/tableService';
import { shrinkImage } from '../../../utils/shrinkImage';
import { LOAD_LEVEL_LABEL } from '../../../types/character';
import {
  ARENA_BACKGROUND_MAX_BYTES,
  ARENA_BACKGROUND_MAX_SIDE,
  ArenaBackground,
  ArenaConfig,
  ArenaEffects,
  Combat,
  CombatEntry,
  GridCalibration,
  GridPoint,
  HIDDEN_TURN_LABEL,
  SharedRuler,
  TOKEN_CATEGORY_LABEL,
  TOKEN_SIZES,
  TOKEN_SIZE_LABEL,
  TokenSize,
  currentTurnName,
  describeHealth,
} from '../../../types/combat';
import { ReceivedPing } from '../useCombat';
import { useTokenPhotos } from './useTokenPhotos';
import { useArenaBackground } from './useArenaBackground';
import ArenaSettings from './ArenaSettings';
import { HealthBar, HealthEditor, healthNumbers } from './TokenHealth';
import ArenaEffectLayers from './ArenaEffectLayers';
import MonsterHealthPanel from './MonsterHealthPanel';
import ArenaRuler from './ArenaRuler';
import EffectsPanel, { BrushSize, EFFECT_FIELD, EFFECT_LAYERS, EffectLayer, EffectMode } from './EffectsPanel';
import { Mask, countCells, coversArea, decodeMask, encodeMask, paintLine } from './arenaMask';
import {
  Cell,
  canPlace,
  cellsBetween,
  clampToArena,
  describeCell,
  formatMeters,
  gridSize,
  initialsOf,
  positionOf,
  remapCell,
  tokenSide,
} from './arenaGeometry';
import './Arena.css';

const BASE_CELL = 40;
const ZOOM_STEPS = [0.5, 0.75, 1, 1.25, 1.5, 2];
const NOTICE_DURATION_MS = 4000;
const PING_DURATION_MS = 3000;
const PING_COOLDOWN_MS = 1000;
const RULER_SEND_INTERVAL_MS = 200;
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

type Tool = 'MOVER' | 'REGUA' | 'MARCAR' | 'EFEITOS';

const TOOL_HINT: Record<Tool, string> = {
  MOVER: 'Selecione um token para mover. Alt + clique ou segurar o dedo num quadrado manda um marcador.',
  REGUA: 'Toque na origem e depois no destino para medir. Todos do combate veem a sua régua na sua cor. Esc limpa a medida.',
  MARCAR: 'Toque num quadrado para mostrar a todos do combate onde olhar.',
  EFEITOS: 'Arraste sobre a Arena para pintar ou apagar a camada escolhida. Monstros na sombra somem para os jogadores.',
};

type LayerMasks = Record<EffectLayer, Mask>;

interface EffectsDraft {
  key: string;
  masks: LayerMasks;
}

interface PaintingState {
  pointerId: number;
  last: Cell | null;
}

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
  rulers: SharedRuler[];
  onToggleChat: () => void;
  onClose: () => void;
  onMove: (combatId: string, entryId: string, x: number, y: number) => void;
  onConfigure: (combatId: string, arena: ArenaConfig) => void;
  onCalibrate: (combatId: string, calibration: GridCalibration) => void;
  onResize: (combatId: string, entryId: string, size: TokenSize) => void;
  onPing: (combatId: string, x: number, y: number) => void;
  onMeasure: (combatId: string, from: GridPoint | null, to: GridPoint | null) => void;
  onSetHealth: (combatId: string, entryId: string, current: number) => void;
  onShowHealth: (combatId: string, entryId: string, visible: boolean) => void;
  onPaint: (combatId: string, effects: ArenaEffects) => void;
  onShowMap: (combatId: string) => void;
  onRemove: (combatId: string, entryId: string) => void;
  renderActions: (combat: Combat) => ReactNode;
}

const sameCell = (a: Cell | null, b: Cell | null) => a !== null && b !== null && a.x === b.x && a.y === b.y;

const isMine = (entry: CombatEntry, viewerId: string | null) =>
  entry.tipo === 'JOGADOR' && String(entry.controladorId) === viewerId;

const calibrationOf = (background: ArenaBackground, metrosPorQuadrado: number): GridCalibration => ({
  quadradoPx: background.quadradoPx,
  deslocamentoXPx: background.deslocamentoXPx,
  deslocamentoYPx: background.deslocamentoYPx,
  linhasVisiveis: background.linhasVisiveis,
  metrosPorQuadrado,
});

const rulerKey = (ruler: RulerState | null) =>
  ruler ? `${ruler.from.x},${ruler.from.y}>${ruler.to ? `${ruler.to.x},${ruler.to.y}` : ''}` : '';

function describeToken(entry: CombatEntry, combat: Combat, viewerId: string | null): string {
  const position = positionOf(entry);
  const parts = [entry.nomePersonagem, TOKEN_CATEGORY_LABEL[entry.categoria]];
  if (position) parts.push(describeCell(position));
  if (entry.tamanho !== 'MEDIO') parts.push(TOKEN_SIZE_LABEL[entry.tamanho].toLowerCase());
  if (entry.vida) parts.push(describeHealth(entry.vida));
  if (combat.turnoDe === entry.id) parts.push('turno atual');
  if (isMine(entry, viewerId)) parts.push('seu token');
  if (entry.oculto) parts.push('oculto para os jogadores');
  if (entry.naSombra && entry.tipo === 'MONSTRO') parts.push('escondido na sombra');
  if (overloaded(entry)) parts.push(LOAD_LEVEL_LABEL[entry.carga ?? 'NORMAL'].toLowerCase());
  return parts.join(', ');
}

const overloaded = (entry: CombatEntry) => entry.carga !== undefined && entry.carga !== 'NORMAL';

function LoadMark({ entry, className }: { entry: CombatEntry; className: string }) {
  if (!overloaded(entry) || !entry.carga) return null;
  return (
    <span
      className={`${className} ${className}--${entry.carga.toLowerCase()}`}
      title={LOAD_LEVEL_LABEL[entry.carga]}
      aria-hidden="true"
    >
      🎒
    </span>
  );
}

function TokenFace({ name, photo }: { name: string; photo: string | null }) {
  return photo ? <img src={photo} alt="" draggable={false} /> : <>{initialsOf(name)}</>;
}

function distanceLabel(from: Cell, to: Cell, metersPerCell: number): string {
  const cells = cellsBetween(from, to);
  return `${formatMeters(cells, metersPerCell)} · ${cells} ${cells === 1 ? 'quadrado' : 'quadrados'}`;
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
  rulers,
  onToggleChat,
  onClose,
  onMove,
  onConfigure,
  onCalibrate,
  onResize,
  onPing,
  onMeasure,
  onSetHealth,
  onShowHealth,
  onPaint,
  onShowMap,
  onRemove,
  renderActions,
}: ArenaProps) {
  const confirm = useConfirm();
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
  const [healthPanelOpen, setHealthPanelOpen] = useState(true);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [draft, setDraft] = useState<GridCalibration | null>(null);
  const [uploading, setUploading] = useState(false);
  const [visibleNotice, setVisibleNotice] = useState<string | null>(null);
  const [effectLayer, setEffectLayer] = useState<EffectLayer>('SOMBRA');
  const [effectMode, setEffectMode] = useState<EffectMode>('PINTAR');
  const [brush, setBrush] = useState<BrushSize>(3);
  const [liveEffects, setLiveEffects] = useState(true);
  const [effectsDraft, setEffectsDraft] = useState<EffectsDraft | null>(null);
  const effectsDraftRef = useRef<EffectsDraft | null>(null);
  const painting = useRef<PaintingState | null>(null);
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
  const measureRef = useRef(onMeasure);
  const sharedRuler = useRef<{ combatId: string | null; key: string }>({ combatId: null, key: '' });
  const lastRulerSentAt = useRef(0);

  const combat = combats.find((c) => c.id === selectedCombatId) ?? combats[0] ?? null;
  const cell = Math.round(BASE_CELL * ZOOM_STEPS[zoomIndex]);
  const photoOf = useTokenPhotos(tableId, combat);
  const backgroundUrl = useArenaBackground(tableId, combat?.id, combat?.arena.fundo?.atualizadoEm);
  const latest = useRef({ combat, cell });
  const backgroundKey = combat?.arena.fundo ? `${combat.id}:${combat.arena.fundo.atualizadoEm}` : null;
  const maskWidth = combat?.arena.largura ?? 0;
  const maskHeight = combat?.arena.altura ?? 0;
  const maskKey = combat ? `${combat.id}:${maskWidth}x${maskHeight}` : '';
  const serverText = (layer: EffectLayer) => combat?.arena[EFFECT_FIELD[layer]] ?? '';
  const serverSignature = EFFECT_LAYERS.map(serverText).join('|');
  const serverMasks = useMemo(() => {
    const texts = serverSignature.split('|');
    const masks = {} as LayerMasks;
    EFFECT_LAYERS.forEach((layer, index) => {
      masks[layer] = decodeMask(texts[index], maskWidth * maskHeight);
    });
    return masks;
  }, [serverSignature, maskWidth, maskHeight]);
  const fullMask = useMemo(() => new Uint8Array(maskWidth * maskHeight).fill(1), [maskWidth, maskHeight]);
  const validDraft = effectsDraft?.key === maskKey ? effectsDraft : null;
  const layerMasks = validDraft?.masks ?? serverMasks;
  const shadowMask = layerMasks.SOMBRA;
  const fogMask = layerMasks.NEVOA;
  const sameAsServer = (draftMasks: LayerMasks) =>
    EFFECT_LAYERS.every((layer) => encodeMask(draftMasks[layer]) === serverText(layer));
  const draftPending = validDraft !== null && !sameAsServer(validDraft.masks);

  const updateEffectsDraft = (next: EffectsDraft | null) => {
    effectsDraftRef.current = next;
    setEffectsDraft(next);
  };

  useEffect(() => {
    const current = effectsDraftRef.current;
    if (!current || painting.current) return;
    if (liveEffects || sameAsServer(current.masks)) {
      effectsDraftRef.current = null;
      setEffectsDraft(null);
    }
  }, [serverSignature]);

  useEffect(() => {
    latest.current = { combat, cell };
  });

  useEffect(() => {
    const current = latest.current.combat;
    const background = current?.arena.fundo;
    setDraft(settingsOpen && current && background ? calibrationOf(background, current.arena.metrosPorQuadrado) : null);
  }, [settingsOpen, backgroundKey]);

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
    const boardRect = board.getBoundingClientRect();
    const viewportRect = viewport.getBoundingClientRect();
    const left = boardRect.left - viewportRect.left + viewport.scrollLeft + position.x * size;
    const top = boardRect.top - viewportRect.top + viewport.scrollTop + position.y * size;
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

  measureRef.current = onMeasure;
  const ongoingCombatIds = useRef(new Set<string>());
  ongoingCombatIds.current = new Set(combats.map((c) => c.id));
  const rulerCombatId = combat?.id ?? null;
  const canShareRuler = canSend && !paused;

  useEffect(() => {
    if (!rulerCombatId || !canShareRuler) return;
    const key = rulerKey(ruler);
    const shared = sharedRuler.current;
    if (shared.combatId === rulerCombatId && shared.key === key) return;
    const share = () => {
      const { combatId: previousCombatId, key: previousKey } = sharedRuler.current;
      const previousStillOn = previousCombatId !== null && ongoingCombatIds.current.has(previousCombatId);
      if (previousStillOn && previousKey && (previousCombatId !== rulerCombatId || !ruler)) {
        measureRef.current(previousCombatId, null, null);
      }
      if (ruler) measureRef.current(rulerCombatId, ruler.from, ruler.to);
      sharedRuler.current = { combatId: rulerCombatId, key };
      lastRulerSentAt.current = Date.now();
    };
    const wait = RULER_SEND_INTERVAL_MS - (Date.now() - lastRulerSentAt.current);
    if (wait <= 0 || !ruler || ruler.fixed) {
      share();
      return;
    }
    const timer = window.setTimeout(share, wait);
    return () => window.clearTimeout(timer);
  }, [ruler, rulerCombatId, canShareRuler]);

  useEffect(
    () => () => {
      const shared = sharedRuler.current;
      if (shared.combatId && shared.key && ongoingCombatIds.current.has(shared.combatId)) {
        measureRef.current(shared.combatId, null, null);
      }
    },
    [],
  );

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
    draft === null &&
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
  const background = arena.fundo;
  const frame = background && draft ? { ...background, ...draft } : background;
  const size = frame ? gridSize(frame) : { largura: arena.largura, altura: arena.altura };
  const grid: ArenaConfig = { ...size, metrosPorQuadrado: draft?.metrosPorQuadrado ?? arena.metrosPorQuadrado };
  const scale = frame ? cell / frame.quadradoPx : 1;
  const gridLeft = frame ? frame.deslocamentoXPx * scale : 0;
  const gridTop = frame ? frame.deslocamentoYPx * scale : 0;
  const mapWidth = Math.max(background ? background.larguraPx * scale : 0, gridLeft + grid.largura * cell);
  const mapHeight = Math.max(background ? background.alturaPx * scale : 0, gridTop + grid.altura * cell);

  const shownPosition = (entry: CombatEntry): Cell | null => {
    const position = positionOf(entry);
    if (!position || !background || !frame || frame === background) return position;
    return remapCell(position, tokenSide(entry), background, frame, size);
  };

  const uploadBackground = async (file: File, prepare: boolean) => {
    if (!tableId) return;
    setUploading(true);
    try {
      const image = await shrinkImage(file, {
        maxSide: ARENA_BACKGROUND_MAX_SIDE,
        maxBytes: ARENA_BACKGROUND_MAX_BYTES,
      });
      await tableService.saveArenaBackground(tableId, combat.id, image, prepare);
    } catch (e: unknown) {
      showNotice(e instanceof Error ? e.message : 'Não foi possível enviar a imagem de fundo.');
    } finally {
      setUploading(false);
    }
  };

  const monsterEntries = combat.participantes.filter((entry) => entry.tipo === 'MONSTRO');
  const showHealthPanel = isMaster && healthPanelOpen && monsterEntries.length > 0;

  const locateMonster = (entryId: string) => {
    const entry = monsterEntries.find((candidate) => candidate.id === entryId);
    if (!entry || !positionOf(entry)) return;
    setSelectedId(entryId);
    setKeyTarget(null);
    setHover(null);
    focusEntry(entryId);
  };

  const removeFromCombat = async (entry: CombatEntry) => {
    const confirmed = await confirm({
      title: `Tirar ${entry.nomePersonagem} do combate?`,
      message: 'O token sai da Arena e da ordem de iniciativa. A ficha continua salva e pode voltar ao combate depois.',
      confirmLabel: 'Tirar do combate',
      danger: true,
    });
    if (!confirmed) return;
    onRemove(combat.id, entry.id);
    clearSelection();
  };

  const removeBackground = async () => {
    if (!tableId) return;
    const confirmed = await confirm({
      title: 'Remover a imagem de fundo?',
      message: 'A Arena volta para o tabuleiro neutro. A grade e as posições dos tokens continuam iguais.',
      confirmLabel: 'Remover',
      danger: true,
    });
    if (!confirmed) return;
    try {
      await tableService.removeArenaBackground(tableId, combat.id);
      setSettingsOpen(false);
    } catch (e: unknown) {
      showNotice(e instanceof Error ? e.message : 'Não foi possível remover a imagem de fundo.');
    }
  };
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

  const effectsEnabled = isMaster && canSend && !paused && draft === null;

  const currentEffects = (): EffectsDraft => {
    const current = effectsDraftRef.current;
    return current && current.key === maskKey ? current : { key: maskKey, masks: serverMasks };
  };

  const sendEffects = (effects: EffectsDraft, layers: EffectLayer[]) => {
    const painted: ArenaEffects = {};
    layers.forEach((layer) => {
      painted[EFFECT_FIELD[layer]] = encodeMask(effects.masks[layer]);
    });
    onPaint(combat.id, painted);
  };

  const publishLive = (next: EffectsDraft, layers: EffectLayer[]) => {
    if (sameAsServer(next.masks)) {
      updateEffectsDraft(null);
      return;
    }
    updateEffectsDraft(next);
    sendEffects(next, layers);
  };

  const replaceLayers = (layers: EffectLayer[], filled: boolean) => {
    const base = currentEffects();
    const masks = { ...base.masks };
    layers.forEach((layer) => {
      masks[layer] = new Uint8Array(arena.largura * arena.altura).fill(filled ? 1 : 0);
    });
    const next = { ...base, masks };
    if (liveEffects) publishLive(next, layers);
    else updateEffectsDraft(next);
  };

  const paintAt = (to: Cell) => {
    const stroke = painting.current;
    if (!stroke) return;
    const from = stroke.last ?? to;
    stroke.last = to;
    const base = currentEffects();
    const painted = paintLine(base.masks[effectLayer], arena.largura, arena.altura, from, to, brush, effectMode === 'PINTAR' ? 1 : 0);
    updateEffectsDraft({ ...base, masks: { ...base.masks, [effectLayer]: painted } });
  };

  const finishPainting = () => {
    if (!painting.current) return;
    painting.current = null;
    const current = effectsDraftRef.current;
    if (liveEffects && current && current.key === maskKey) publishLive(current, [effectLayer]);
  };

  const cellFromPointer = (clientX: number, clientY: number): Cell | null => {
    const board = boardRef.current;
    if (!board) return null;
    const rect = board.getBoundingClientRect();
    const pointed = { x: Math.floor((clientX - rect.left) / cell), y: Math.floor((clientY - rect.top) / cell) };
    return clampToArena(grid, pointed, 1);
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
    if (!canPlace(grid, combat.participantes, entry, target)) {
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
    if (tool === 'EFEITOS') {
      if (!effectsEnabled || event.button !== 0) return;
      const start = cellFromPointer(event.clientX, event.clientY);
      if (!start) return;
      boardRef.current?.setPointerCapture(event.pointerId);
      painting.current = { pointerId: event.pointerId, last: null };
      paintAt(start);
      return;
    }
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
    if (painting.current && painting.current.pointerId === event.pointerId) {
      const target = cellFromPointer(event.clientX, event.clientY);
      if (target) paintAt(target);
      return;
    }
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
        grid,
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
      const target = clampToArena(grid, pointed, tokenSide(selected));
      if (!sameCell(target, hover)) {
        setHover(target);
        setKeyTarget(null);
      }
    }
  };

  const handlePointerUp = (event: PointerEvent<HTMLDivElement>) => {
    if (painting.current && painting.current.pointerId === event.pointerId) {
      finishPainting();
      return;
    }
    if (longPress.current?.pointerId === event.pointerId) cancelLongPress();
    if (clickGuardUntil.current - Date.now() > CLICK_GUARD_MS) guardClick(CLICK_GUARD_MS);
    if (!drag || event.pointerId !== drag.pointerId) return;
    const entry = entries.find((e) => e.id === drag.entryId);
    guardClick(CLICK_GUARD_MS);
    if (drag.moved) {
      if (entry) requestMove(entry, drag.target);
    } else if (entry) {
      toggleSelection(entry);
    }
    setDrag(null);
  };

  const toggleSelection = (entry: CombatEntry) => {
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

  const handleTokenClick = (event: MouseEvent<HTMLButtonElement>, entry: CombatEntry) => {
    if (tool !== 'MOVER' || event.altKey) return;
    event.stopPropagation();
    if (clickGuarded()) return;
    toggleSelection(entry);
  };

  const handleBoardClick = (event: MouseEvent<HTMLDivElement>) => {
    if (clickGuarded() || tool === 'EFEITOS') return;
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
      announce(`Distância: ${distanceLabel(ruler.from, pointed, grid.metrosPorQuadrado)}.`);
      return;
    }
    if (!selected || !canMove(selected)) return;
    requestMove(selected, clampToArena(grid, pointed, tokenSide(selected)));
  };

  const handleTokenKeyDown = (event: KeyboardEvent<HTMLButtonElement>, entry: CombatEntry) => {
    if (selectedId !== entry.id || !canMove(entry)) return;
    const origin = positionOf(entry);
    if (!origin) return;
    const step = ARROW_STEPS[event.key];
    if (step) {
      event.preventDefault();
      const base = keyTarget ?? origin;
      const next = clampToArena(grid, { x: base.x + step.x, y: base.y + step.y }, tokenSide(entry));
      setKeyTarget(next);
      setHover(null);
      const blocked = canPlace(grid, combat.participantes, entry, next) ? '' : ', ocupado';
      announce(`Destino ${describeCell(next)}, ${formatMeters(cellsBetween(origin, next), grid.metrosPorQuadrado)}${blocked}.`);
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
    preview !== null && movingEntry !== null && canPlace(grid, combat.participantes, movingEntry, preview);
  const visiblePings = pings.filter((p) => p.combateId === combat.id);
  const rulerEnd = ruler ? ruler.to : null;
  const rulerText = ruler && rulerEnd ? distanceLabel(ruler.from, rulerEnd, grid.metrosPorQuadrado) : null;
  const myRulerColor = isMaster
    ? combat.corDaReguaDoMestre
    : combat.participantes.find((entry) => isMine(entry, viewerId))?.corDaRegua;
  const othersRulers = rulers.filter(
    (r): r is SharedRuler & { origem: GridPoint } =>
      r.combateId === combat.id && r.origem !== null && String(r.autorId) !== viewerId,
  );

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
                <LoadMark entry={entry} className="arena-strip-load" />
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
          draft={draft}
          disabled={!canSend || paused}
          uploading={uploading}
          onDraftChange={setDraft}
          onApplySize={(next) => {
            onConfigure(combat.id, next);
            setSettingsOpen(false);
          }}
          onApplyCalibration={(next) => {
            onCalibrate(combat.id, next);
            setSettingsOpen(false);
          }}
          onUpload={uploadBackground}
          onRemoveBackground={removeBackground}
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
          {isMaster && (
            <button
              type="button"
              className={`btn btn-ghost ${tool === 'EFEITOS' ? 'is-active' : ''}`}
              aria-pressed={tool === 'EFEITOS'}
              disabled={draft !== null}
              onClick={() => chooseTool('EFEITOS')}
            >
              🎨 Efeitos do mapa
            </button>
          )}
          {isMaster && monsterEntries.length > 0 && (
            <button
              type="button"
              className={`btn btn-ghost ${healthPanelOpen ? 'is-active' : ''}`}
              aria-pressed={healthPanelOpen}
              onClick={() => setHealthPanelOpen((open) => !open)}
            >
              ❤ Vida dos monstros
            </button>
          )}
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
        <p className="arena-tool-hint muted">
          {tool === 'REGUA' && myRulerColor && (
            <span
              className="arena-ruler-swatch"
              style={{ background: myRulerColor }}
              title="A cor da sua régua"
              aria-hidden="true"
            />
          )}
          {rulerText && tool === 'REGUA' ? `📏 ${rulerText}` : TOOL_HINT[tool]}
        </p>
      </div>

      {isMaster && tool === 'EFEITOS' && (
        <EffectsPanel
          layer={effectLayer}
          mode={effectMode}
          brush={brush}
          live={liveEffects}
          pending={draftPending}
          disabled={!effectsEnabled}
          layerEmpty={countCells(layerMasks[effectLayer]) === 0}
          allEmpty={EFFECT_LAYERS.every((layer) => countCells(layerMasks[layer]) === 0)}
          onLayer={setEffectLayer}
          onMode={setEffectMode}
          onBrush={setBrush}
          onLive={setLiveEffects}
          onCoverAll={() => replaceLayers([effectLayer], true)}
          onClearLayer={() => replaceLayers([effectLayer], false)}
          onClearAll={() => replaceLayers(EFFECT_LAYERS, false)}
          onApply={() => {
            const current = effectsDraftRef.current;
            if (current && current.key === maskKey) sendEffects(current, EFFECT_LAYERS);
          }}
          onDiscard={() => updateEffectsDraft(null)}
        />
      )}

      {arena.mapaEmPreparo && isMaster && (
        <div className="arena-banner arena-banner--preparing" role="status">
          <span>
            Mapa em preparo: os jogadores ainda não veem a imagem nem as áreas pintadas. Ajuste a grade, pinte a
            sombra, a névoa e os climas onde quiser e depois mostre o mapa.
          </span>
          <button
            type="button"
            className="btn btn-primary"
            disabled={!canSend || paused}
            onClick={() => onShowMap(combat.id)}
          >
            👁 Mostrar o mapa aos jogadores
          </button>
        </div>
      )}
      {arena.mapaEmPreparo && !isMaster && (
        <p className="arena-banner arena-banner--preparing" role="status">
          O mestre está preparando o mapa desta Arena.
        </p>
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

      <div className="arena-body">
      <div className="arena-viewport" ref={viewportRef}>
        <div className={`arena-map ${background ? 'has-background' : ''}`} style={{ width: mapWidth, height: mapHeight }}>
        {background && backgroundUrl && (
          <img
            className="arena-map-image"
            src={backgroundUrl}
            alt=""
            draggable={false}
            style={{ width: background.larguraPx * scale, height: background.alturaPx * scale }}
          />
        )}
        <div
          ref={boardRef}
          className={[
            'arena-board',
            `arena-board--${tool.toLowerCase()}`,
            drag ? 'is-dragging' : '',
            background ? 'is-on-map' : '',
            frame && !frame.linhasVisiveis ? 'is-gridless' : '',
            draft ? 'is-calibrating' : '',
          ]
            .filter(Boolean)
            .join(' ')}
          style={{
            left: gridLeft,
            top: gridTop,
            width: grid.largura * cell,
            height: grid.altura * cell,
            ['--arena-cell' as string]: `${cell}px`,
          }}
          onPointerDown={handleBoardPointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerCancel={() => {
            finishPainting();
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
          {draft === null && (
            <ArenaEffectLayers
              masks={arena.mapaEmPreparo && !isMaster ? { ...layerMasks, SOMBRA: fullMask } : layerMasks}
              width={arena.largura}
              height={arena.altura}
              isMaster={isMaster}
            />
          )}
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
                  {formatMeters(cellsBetween(previewOrigin, preview), grid.metrosPorQuadrado)}
                </span>
              )}
            </div>
          )}

          {entries.map((entry) => {
            const position = shownPosition(entry);
            if (!position) return null;
            const side = tokenSide(entry);
            const mine = isMine(entry, viewerId);
            const classes = [
              'arena-token',
              `arena-token--${entry.categoria.toLowerCase()}`,
              combat.turnoDe === entry.id ? 'is-turn' : '',
              mine ? 'is-mine' : '',
              entry.oculto ? 'is-hidden' : '',
              entry.vida && entry.vida.percentual <= 0 ? 'is-down' : '',
              draft === null && coversArea(fogMask, arena.largura, position.x, position.y, side, false)
                ? 'is-fogged'
                : '',
              isMaster && entry.tipo === 'MONSTRO' && draft === null &&
              coversArea(shadowMask, arena.largura, position.x, position.y, side, true)
                ? 'is-shadowed'
                : '',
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
                title={
                  healthNumbers(entry.vida)
                    ? `${entry.nomePersonagem} · ${healthNumbers(entry.vida)}`
                    : entry.nomePersonagem
                }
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
                {entry.vida && <HealthBar health={entry.vida} />}
                <LoadMark entry={entry} className="arena-token-load" />
              </button>
            );
          })}

          {othersRulers.map((r) => (
            <ArenaRuler
              key={`${r.combateId}-${r.autorId}`}
              from={r.origem}
              to={r.destino}
              color={r.cor}
              label={r.destino ? `${r.autor} · ${distanceLabel(r.origem, r.destino, grid.metrosPorQuadrado)}` : r.autor}
              cell={cell}
              width={grid.largura * cell}
              height={grid.altura * cell}
            />
          ))}
          {ruler && (
            <ArenaRuler
              from={ruler.from}
              to={rulerEnd}
              color={myRulerColor}
              label={rulerText}
              cell={cell}
              width={grid.largura * cell}
              height={grid.altura * cell}
            />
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
      </div>
        {showHealthPanel && (
          <MonsterHealthPanel
            entries={monsterEntries}
            selectedId={selectedId}
            disabled={!canSend || paused}
            onSetHealth={(entryId, current) => onSetHealth(combat.id, entryId, current)}
            onShowHealth={(entryId, visible) => onShowHealth(combat.id, entryId, visible)}
            onLocate={locateMonster}
            onClose={() => setHealthPanelOpen(false)}
          />
        )}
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
          {isMaster && selected.tipo === 'MONSTRO' && (
            <HealthEditor
              entry={selected}
              disabled={!canSend || paused}
              onSetHealth={(current) => onSetHealth(combat.id, selected.id, current)}
              onShowHealth={(visible) => onShowHealth(combat.id, selected.id, visible)}
            />
          )}
          {selected.tipo === 'JOGADOR' && healthNumbers(selected.vida) && (
            <span className="arena-health-readout">❤ {healthNumbers(selected.vida)} · da ficha</span>
          )}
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
          {isMaster && selected.tipo === 'MONSTRO' && (
            <button
              type="button"
              className="btn btn-danger"
              disabled={!canSend || paused}
              onClick={() => void removeFromCombat(selected)}
            >
              Tirar do combate
            </button>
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
