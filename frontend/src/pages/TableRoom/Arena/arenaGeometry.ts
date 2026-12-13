import { ARENA_MAX_SIDE, ARENA_MIN_SIDE, ArenaConfig, CombatEntry, TOKEN_SIDE } from '../../../types/combat';

export interface Cell {
  x: number;
  y: number;
}

export function tokenSide(entry: CombatEntry): number {
  return TOKEN_SIDE[entry.tamanho] ?? 1;
}

export function positionOf(entry: CombatEntry): Cell | null {
  return entry.x === null || entry.y === null ? null : { x: entry.x, y: entry.y };
}

export function insideArena(arena: ArenaConfig, cell: Cell, side: number): boolean {
  return cell.x >= 0 && cell.y >= 0 && cell.x + side <= arena.largura && cell.y + side <= arena.altura;
}

export function clampToArena(arena: ArenaConfig, cell: Cell, side: number): Cell {
  return {
    x: Math.max(0, Math.min(cell.x, arena.largura - side)),
    y: Math.max(0, Math.min(cell.y, arena.altura - side)),
  };
}

function overlaps(a: Cell, aSide: number, b: Cell, bSide: number): boolean {
  return a.x < b.x + bSide && b.x < a.x + aSide && a.y < b.y + bSide && b.y < a.y + aSide;
}

export function canPlace(arena: ArenaConfig, entries: CombatEntry[], moving: CombatEntry, target: Cell): boolean {
  const side = tokenSide(moving);
  if (!insideArena(arena, target, side)) return false;
  return entries.every((other) => {
    if (other.id === moving.id) return true;
    const position = positionOf(other);
    return position === null || !overlaps(target, side, position, tokenSide(other));
  });
}

export function cellsBetween(from: Cell, to: Cell): number {
  return Math.max(Math.abs(from.x - to.x), Math.abs(from.y - to.y));
}

export interface GridFrame {
  quadradoPx: number;
  deslocamentoXPx: number;
  deslocamentoYPx: number;
}

export interface GridSize {
  largura: number;
  altura: number;
}

const gridSide = (px: number, offset: number, cellPx: number) =>
  Math.max(ARENA_MIN_SIDE, Math.min(ARENA_MAX_SIDE, Math.floor((px - offset) / cellPx)));

export function gridSize(background: GridFrame & { larguraPx: number; alturaPx: number }): GridSize {
  return {
    largura: gridSide(background.larguraPx, background.deslocamentoXPx, background.quadradoPx),
    altura: gridSide(background.alturaPx, background.deslocamentoYPx, background.quadradoPx),
  };
}

export function remapCell(cell: Cell, side: number, from: GridFrame, to: GridFrame, size: GridSize): Cell {
  const centerX = from.deslocamentoXPx + (cell.x + side / 2) * from.quadradoPx;
  const centerY = from.deslocamentoYPx + (cell.y + side / 2) * from.quadradoPx;
  const x = Math.round((centerX - to.deslocamentoXPx) / to.quadradoPx - side / 2);
  const y = Math.round((centerY - to.deslocamentoYPx) / to.quadradoPx - side / 2);
  return {
    x: Math.max(0, Math.min(x, size.largura - side)),
    y: Math.max(0, Math.min(y, size.altura - side)),
  };
}

export function describeCell(cell: Cell): string {
  return `coluna ${cell.x + 1}, linha ${cell.y + 1}`;
}

export function formatMeters(cells: number, metersPerCell: number): string {
  const meters = Math.round(cells * metersPerCell * 10) / 10;
  return `${meters.toLocaleString('pt-BR')} m`;
}

export function initialsOf(name: string): string {
  const words = name.trim().split(/\s+/).filter(Boolean);
  if (words.length === 0) return '?';
  const letters = words.length === 1 ? words[0].slice(0, 2) : words[0][0] + words[1][0];
  return letters.toUpperCase();
}
