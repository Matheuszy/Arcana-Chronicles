import type { RollMode } from './chat';
import type { LoadLevel } from './character';

export type CombatPhase = 'INICIATIVA' | 'EM_ANDAMENTO';

export type CombatEntryKind = 'JOGADOR' | 'MONSTRO';

export interface Initiative {
  dados: number[];
  mantido: number;
  modificadorDestreza: number;
  bonusIniciativa: number;
  total: number;
  modo: RollMode;
}

export type ReactionKind = 'ATAQUE_DE_OPORTUNIDADE' | 'OUTRA';

export const REACTION_KIND_LABEL: Record<ReactionKind, string> = {
  ATAQUE_DE_OPORTUNIDADE: 'Ataque de oportunidade',
  OUTRA: 'Outra reação',
};

export const MAX_REACTION_DESCRIPTION = 80;

export interface Reaction {
  tipo: ReactionKind;
  descricao: string | null;
}

export function reactionLabel(reaction: Reaction): string {
  if (!reaction.descricao) return REACTION_KIND_LABEL[reaction.tipo];
  return reaction.tipo === 'OUTRA' ? reaction.descricao : `${REACTION_KIND_LABEL[reaction.tipo]}: ${reaction.descricao}`;
}

export type TokenSize = 'MINUSCULO' | 'PEQUENO' | 'MEDIO' | 'GRANDE' | 'ENORME' | 'IMENSO';

export const TOKEN_SIZES: TokenSize[] = ['MINUSCULO', 'PEQUENO', 'MEDIO', 'GRANDE', 'ENORME', 'IMENSO'];

export const TOKEN_SIZE_LABEL: Record<TokenSize, string> = {
  MINUSCULO: 'Minúsculo',
  PEQUENO: 'Pequeno',
  MEDIO: 'Médio',
  GRANDE: 'Grande',
  ENORME: 'Enorme',
  IMENSO: 'Imenso',
};

export const TOKEN_SIDE: Record<TokenSize, number> = {
  MINUSCULO: 1,
  PEQUENO: 1,
  MEDIO: 1,
  GRANDE: 2,
  ENORME: 3,
  IMENSO: 4,
};

export type TokenCategory = 'JOGADOR' | 'ALIADO' | 'MONSTRO' | 'CHEFE';

export const TOKEN_CATEGORY_LABEL: Record<TokenCategory, string> = {
  JOGADOR: 'jogador',
  ALIADO: 'NPC aliado',
  MONSTRO: 'monstro',
  CHEFE: 'chefe',
};

export interface ArenaConfig {
  largura: number;
  altura: number;
  metrosPorQuadrado: number;
}

export interface ArenaBackground {
  larguraPx: number;
  alturaPx: number;
  atualizadoEm: string;
  quadradoPx: number;
  deslocamentoXPx: number;
  deslocamentoYPx: number;
  linhasVisiveis: boolean;
  emPreparo?: boolean;
}

export interface ArenaState extends ArenaConfig {
  fundo: ArenaBackground | null;
  sombra?: string;
  nevoa?: string;
  chuva?: string;
  neve?: string;
  brasas?: string;
  mapaEmPreparo?: boolean;
}

export interface ArenaEffects {
  sombra?: string;
  nevoa?: string;
  chuva?: string;
  neve?: string;
  brasas?: string;
}

export interface GridCalibration {
  quadradoPx: number;
  deslocamentoXPx: number;
  deslocamentoYPx: number;
  linhasVisiveis: boolean;
  metrosPorQuadrado: number;
}

export const ARENA_MIN_SIDE = 5;
export const ARENA_MAX_SIDE = 50;
export const GRID_MIN_CELL_PX = 10;
export const GRID_MAX_CELL_PX = 400;
export const ARENA_BACKGROUND_MAX_SIDE = 2048;
export const ARENA_BACKGROUND_MAX_BYTES = 800 * 1024;

export interface TokenHealth {
  atual: number | null;
  maxima: number | null;
  percentual: number;
}

export type HealthTone = 'cheia' | 'media' | 'baixa' | 'caida';

export function healthTone(health: TokenHealth): HealthTone {
  if (health.percentual <= 0) return 'caida';
  if (health.percentual > 50) return 'cheia';
  if (health.percentual > 25) return 'media';
  return 'baixa';
}

export function describeHealth(health: TokenHealth): string {
  if (health.atual !== null && health.maxima !== null) return `vida ${health.atual} de ${health.maxima}`;
  if (health.percentual <= 0) return 'caído';
  return `vida em ${health.percentual}%`;
}

export interface CombatEntry {
  id: string;
  tipo: CombatEntryKind;
  controladorId: number;
  personagemId: number | null;
  grupo: string | null;
  nomeJogador: string;
  nomePersonagem: string;
  aguardandoRolagem: boolean;
  rerolagemLiberada: boolean;
  aguardandoFimDoTurno: boolean;
  oculto: boolean;
  reacaoUsada: boolean;
  reacaoAberta: Reaction | null;
  iniciativa: Initiative | null;
  x: number | null;
  y: number | null;
  tamanho: TokenSize;
  categoria: TokenCategory;
  vida?: TokenHealth | null;
  vidaVisivel?: boolean;
  naSombra?: boolean;
  carga?: LoadLevel;
  corDaRegua?: string | null;
  fotoAtualizadaEm?: string | null;
}

export interface Combat {
  id: string;
  nome: string;
  fase: CombatPhase;
  rodada: number;
  turnoDe: string | null;
  controladorDoTurno: number | null;
  turnoOculto: boolean;
  arena: ArenaState;
  corDaReguaDoMestre?: string;
  participantes: CombatEntry[];
}

export interface MonsterGroup {
  personagemId: number;
  quantidade: number;
  nome?: string;
  oculto?: boolean;
}

export interface CombatSummary {
  id: string;
  nome: string;
  fase: CombatPhase;
  rodada: number;
  jogadores: string[];
}

export interface CombatArrival {
  combateId: string;
  combateNome: string;
  nomes: string[];
}

export interface ArenaPing {
  combateId: string;
  x: number;
  y: number;
  autor: string;
}

export interface GridPoint {
  x: number;
  y: number;
}

export interface SharedRuler {
  combateId: string;
  autorId: number;
  autor: string;
  cor: string | null;
  origem: GridPoint | null;
  destino: GridPoint | null;
}

export interface CombatsView {
  completos: Combat[];
  resumos: CombatSummary[];
}

export interface CombatCommand {
  combateId?: string;
  nome?: string;
  jogadores?: number[];
  monstros?: MonsterGroup[];
  entradas?: string[];
  modo?: RollMode;
  entradaId?: string;
  tipoReacao?: ReactionKind;
  descricao?: string;
  x?: number;
  y?: number;
  largura?: number;
  altura?: number;
  metrosPorQuadrado?: number;
  tamanho?: TokenSize;
  quadradoPx?: number;
  deslocamentoXPx?: number;
  deslocamentoYPx?: number;
  linhasVisiveis?: boolean;
  vidaAtual?: number;
  vidaVisivel?: boolean;
  sombra?: string;
  nevoa?: string;
  chuva?: string;
  neve?: string;
  brasas?: string;
  xDestino?: number;
  yDestino?: number;
}

export const MAX_MONSTERS_PER_GROUP = 20;
export const MAX_MONSTER_NAME_LENGTH = 60;
export const MAX_COMBAT_NAME_LENGTH = 60;

export const HIDDEN_TURN_LABEL = 'Turno do mestre';

export const BLOCKED_ROLL_DURING_COMBAT =
  'Durante o combate você só pode rolar dados no seu turno, numa reação ou quando for chamado para um teste.';

export function isMyTurn(combat: Combat | null, viewerId: string | null): boolean {
  return (
    combat !== null &&
    combat.fase === 'EM_ANDAMENTO' &&
    combat.controladorDoTurno !== null &&
    String(combat.controladorDoTurno) === viewerId
  );
}

export function controlsAnyEntry(combat: Combat, viewerId: string | null): boolean {
  return combat.participantes.some((entry) => String(entry.controladorId) === viewerId);
}

export function canRollFreely(combats: Combat[], viewerId: string | null): boolean {
  const involved = combats.filter((combat) => controlsAnyEntry(combat, viewerId));
  return (
    involved.length === 0 ||
    involved.some(
      (combat) =>
        isMyTurn(combat, viewerId) ||
        combat.participantes.some((entry) => entry.reacaoAberta !== null && String(entry.controladorId) === viewerId),
    )
  );
}

export function combatOfPlayer(combats: Combat[], viewerId: string | null): Combat | null {
  return (
    combats.find((combat) =>
      combat.participantes.some((entry) => entry.tipo === 'JOGADOR' && String(entry.controladorId) === viewerId),
    ) ?? null
  );
}

export interface HelpReaction {
  usesReaction: boolean;
  blockedReason: string | null;
}

export function helpReactionFor(combat: Combat | null, viewerId: string | null): HelpReaction {
  const mine = combat?.participantes.find(
    (entry) => entry.tipo === 'JOGADOR' && String(entry.controladorId) === viewerId,
  );
  if (!combat || !mine) return { usesReaction: false, blockedReason: null };
  if (combat.fase !== 'EM_ANDAMENTO' || !mine.iniciativa) {
    return { usesReaction: true, blockedReason: 'Role a iniciativa antes de ajudar ou atrapalhar.' };
  }
  if (combat.turnoDe === mine.id) {
    return { usesReaction: true, blockedReason: 'No seu turno você não pode usar a reação para ajudar ou atrapalhar.' };
  }
  if (mine.reacaoUsada) {
    return {
      usesReaction: true,
      blockedReason: 'Sua reação já foi usada nesta rodada. Ela volta no início do seu turno.',
    };
  }
  return { usesReaction: true, blockedReason: null };
}

export function arrivalSentence(names: string[]): string {
  if (names.length === 1) return `${names[0]} entrou na partida`;
  const list = `${names.slice(0, -1).join(', ')} e ${names[names.length - 1]}`;
  return `${list} entraram na partida`;
}

export function pendingInitiatives(combat: Combat): number {
  return combat.participantes.filter((entry) => entry.aguardandoRolagem).length;
}

export function currentTurnName(combat: Combat): string | null {
  if (combat.fase !== 'EM_ANDAMENTO') return null;
  const name = combat.participantes.find((entry) => entry.id === combat.turnoDe)?.nomePersonagem ?? null;
  return name ?? (combat.turnoOculto ? HIDDEN_TURN_LABEL : null);
}
