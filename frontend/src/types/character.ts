export type CharacterKind = 'PLAYER' | 'NPC_FRIENDLY' | 'MONSTER' | 'BOSS';

export interface Attributes {
  forca: number;
  destreza: number;
  constituicao: number;
  inteligencia: number;
  sabedoria: number;
  carisma: number;
}

/** Todas as perícias do D&D 5e */
export type SkillKey =
  | 'acrobacia'
  | 'arcanismo'
  | 'atletismo'
  | 'atuacao'
  | 'enganacao'
  | 'furtividade'
  | 'historia'
  | 'intuicao'
  | 'intimidacao'
  | 'investigacao'
  | 'lidarComAnimais'
  | 'medicina'
  | 'natureza'
  | 'percepcao'
  | 'persuasao'
  | 'prestidigitacao'
  | 'religiao'
  | 'sobrevivencia';

export interface Spell {
  name: string;
  level: number; // 0 = truque (cantrip)
  description?: string | null;
  school?: string | null;
  castingTime?: string | null;
  range?: string | null;
  components?: string | null;
  material?: string | null;
  duration?: string | null;
  concentration?: boolean;
  ritual?: boolean;
  higherLevels?: string | null;
  classes?: string | null;
  catalogKey?: string | null;
  versaoRegras?: string | null;
  desatualizada?: boolean;
  editada?: boolean;
}

export interface CatalogSpellSummary {
  chave: string;
  nome: string;
  nomeIngles: string;
  nivel: number;
  escola: string;
  classes: string[];
}

export interface CatalogSpell extends CatalogSpellSummary {
  versaoRegras: string;
  tempoConjuracao: string;
  alcance: string;
  componentes: string;
  material: string | null;
  duracao: string;
  concentracao: boolean;
  ritual: boolean;
  descricao: string;
  niveisSuperiores: string | null;
}

export const spellFromCatalog = (catalog: CatalogSpell): Spell => ({
  name: catalog.nome,
  level: catalog.nivel,
  description: catalog.descricao,
  school: catalog.escola,
  castingTime: catalog.tempoConjuracao,
  range: catalog.alcance,
  components: catalog.componentes,
  material: catalog.material,
  duration: catalog.duracao,
  concentration: catalog.concentracao,
  ritual: catalog.ritual,
  higherLevels: catalog.niveisSuperiores,
  classes: catalog.classes.join(', '),
  catalogKey: catalog.chave,
  versaoRegras: catalog.versaoRegras,
  desatualizada: false,
  editada: false,
});

export const MAX_SPELL_NAME_LENGTH = 100;

/** Slots de magia por círculo (1–9) */
export type SpellSlots = Record<string, number>; // { "1": 4, "2": 3, ... }

export type AttributeBonuses = Partial<Record<keyof Attributes, number>>;

export type SkillBonuses = Partial<Record<SkillKey, number>>;

export const MAX_PROFICIENCY_BONUS = 20;

export interface ClassEntry {
  classe: string;
  subclasse: string;
  nivel: number;
  dadoVida?: number;
  dadosVidaDisponiveis?: number;
}

export const HIT_DICE = [6, 8, 10, 12] as const;
export const DEFAULT_HIT_DIE = 8;
export const MAX_SHEET_ROLL_DICE = 20;
export const MAX_SHEET_ROLL_MODIFIER = 20;

export type SheetRollType = 'VIDA' | 'DADOS_DE_VIDA' | 'MOEDAS' | 'ATRIBUTOS';

export type Coin = 'COBRE' | 'PRATA' | 'ELECTRO' | 'OURO' | 'PLATINA';

export type CoinField = 'moedasCobre' | 'moedasPrata' | 'moedasElectro' | 'moedasOuro' | 'moedasPlatina';

export const COINS: ReadonlyArray<{ coin: Coin; field: CoinField; label: string; short: string }> = [
  { coin: 'COBRE', field: 'moedasCobre', label: 'Cobre', short: 'PC' },
  { coin: 'PRATA', field: 'moedasPrata', label: 'Prata', short: 'PP' },
  { coin: 'ELECTRO', field: 'moedasElectro', label: 'Electro', short: 'PE' },
  { coin: 'OURO', field: 'moedasOuro', label: 'Ouro', short: 'PO' },
  { coin: 'PLATINA', field: 'moedasPlatina', label: 'Platina', short: 'PL' },
];

export const MAX_COINS = 1000000;
export const MAX_COIN_MULTIPLIER = 1000;
export const COIN_DICE = [4, 6, 8, 10, 12, 20, 100] as const;

export interface CoinAddRequest {
  moeda: Coin;
  quantidade: number;
}

export interface CoinRollRequest {
  moeda: Coin;
  lados: number;
  quantidade: number;
  modificador: number;
  multiplicador: number;
}

export interface SheetRoll {
  id: string;
  tipo: SheetRollType;
  descricao: string;
  expressao: string;
  resultados: number[];
  total: number;
  createdAt: string;
}

export interface SheetRollOutcome {
  rolagem: SheetRoll;
  ficha: Character;
}

export interface HitPointRollRequest {
  lados: number;
  quantidade: number;
  modificador: number;
}

export interface HitDiceSpendRequest {
  classe: number;
  quantidade: number;
  modificador: number;
}

export type EquipmentType = 'ARMA' | 'ARMADURA';

export interface Ability {
  nome: string;
  descricao?: string | null;
}

export interface Equipment {
  tipo: EquipmentType;
  nome: string;
  dano?: string | null;
  atributo?: keyof Attributes | null;
  classeArmadura?: number | null;
  propriedades?: string | null;
  tipoDano?: string | null;
  maestria?: WeaponMastery | null;
  pesoKg?: number | null;
  catalogKey?: string | null;
  editada?: boolean;
}

export const WEAPON_MASTERIES = [
  'Trespassar',
  'Raspão',
  'Ágil',
  'Empurrar',
  'Enfraquecer',
  'Lentidão',
  'Derrubar',
  'Atormentar',
] as const;

export type WeaponMastery = (typeof WEAPON_MASTERIES)[number];

export type EquipmentCategory = 'ARMA' | 'ARMADURA' | 'EQUIPAMENTO_DE_AVENTURA' | 'FERRAMENTA';

export interface CatalogEquipment {
  chave: string;
  nome: string;
  versaoRegras: string;
  categoria: EquipmentCategory;
  subcategoria: string;
  quantidade: number;
  precoEmPc: number;
  preco: string;
  pesoKg: number;
  dano: string | null;
  tipoDano: string | null;
  propriedades: string | null;
  classeArmadura: number | null;
  somaDestreza: boolean | null;
  destrezaMaxima: number | null;
  regraDeClasseArmadura: string | null;
  forcaMinima: number | null;
  desvantagemFurtividade: boolean;
  maestria: WeaponMastery | null;
  tipoNaFicha: EquipmentType | null;
  danoNaFicha: string | null;
  propriedadesNaFicha: string | null;
}

export const MAX_EQUIPMENT_WEIGHT_KG = 9999;
export const MAX_EQUIPMENT_DAMAGE_TYPE_LENGTH = 20;

function defaultWeaponAttribute(catalog: CatalogEquipment, attributes: Attributes): keyof Attributes {
  if (catalog.subcategoria.endsWith('à distância')) return 'destreza';
  const finesse = (catalog.propriedades ?? '').toLowerCase().includes('acuidade');
  return finesse && attributes.destreza > attributes.forca ? 'destreza' : 'forca';
}

export function equipmentFromCatalog(
  catalog: CatalogEquipment,
  attributes: Attributes,
  keep?: Pick<Equipment, 'atributo'>,
): Equipment {
  const weapon = catalog.tipoNaFicha === 'ARMA';
  return {
    tipo: catalog.tipoNaFicha ?? 'ARMA',
    nome: catalog.nome,
    dano: weapon ? catalog.danoNaFicha : null,
    atributo: weapon ? keep?.atributo ?? defaultWeaponAttribute(catalog, attributes) : null,
    classeArmadura: weapon ? null : catalog.classeArmadura,
    propriedades: catalog.propriedadesNaFicha,
    tipoDano: weapon ? catalog.tipoDano : null,
    maestria: weapon ? catalog.maestria : null,
    pesoKg: catalog.pesoKg,
    catalogKey: catalog.chave,
    editada: false,
  };
}

export function formatWeight(kg: number): string {
  return `${kg.toLocaleString('pt-BR', { maximumFractionDigits: 3 })} kg`;
}

export interface SheetItem {
  nome: string;
  quantidade: number;
  pesoKg?: number | null;
  catalogKey?: string | null;
  editado?: boolean;
}

export const MAX_ITEM_QUANTITY = 9999;

export function catalogWeightPerUnit(catalog: CatalogEquipment): number {
  return Math.round((catalog.pesoKg / catalog.quantidade) * 10000) / 10000;
}

export function itemFromCatalog(catalog: CatalogEquipment, quantidade = catalog.quantidade): SheetItem {
  return {
    nome: catalog.nome,
    quantidade,
    pesoKg: catalogWeightPerUnit(catalog),
    catalogKey: catalog.chave,
    editado: false,
  };
}

export function itemTotalWeight(item: SheetItem): number | null {
  return item.pesoKg == null ? null : Math.round(item.pesoKg * item.quantidade * 1000) / 1000;
}

export function itemLabel(item: SheetItem): string {
  return item.quantidade > 1 ? `${item.nome} ×${item.quantidade}` : item.nome;
}

export function sameItem(a: SheetItem, b: SheetItem): boolean {
  return a.nome === b.nome && a.quantidade === b.quantidade;
}

export const EQUIPMENT_TYPE_LABEL: Record<EquipmentType, string> = {
  ARMA: 'Arma',
  ARMADURA: 'Armadura',
};

export type MovementType = 'VOO' | 'NATACAO' | 'ESCALADA' | 'ESCAVACAO' | 'BONUS_CAMINHADA';

export const MOVEMENT_TYPES: MovementType[] = ['VOO', 'NATACAO', 'ESCALADA', 'ESCAVACAO', 'BONUS_CAMINHADA'];

export const MOVEMENT_TYPE_LABEL: Record<MovementType, string> = {
  VOO: 'Voo',
  NATACAO: 'Natação',
  ESCALADA: 'Escalada',
  ESCAVACAO: 'Escavação',
  BONUS_CAMINHADA: 'Bônus de caminhada',
};

export interface AdditionalMovement {
  tipo: MovementType;
  metros: number;
  origem?: string | null;
  temporario: boolean;
}

export const MAX_MOVEMENT = 300;
export const MAX_EXTRA_ARMOR_CLASS = 20;
export const MIN_INITIATIVE_BONUS = -10;
export const MAX_INITIATIVE_BONUS = 20;

export function totalArmorClass(character: Character): number {
  return character.classeArmaduraTotal ?? character.armorClass + (character.caAdicional ?? 0);
}
export const MAX_ADDITIONAL_MOVEMENTS = 10;
export const MAX_MOVEMENT_ORIGIN_LENGTH = 60;

export interface EquipmentPack {
  chave: string;
  nome: string;
  itens: SheetItem[];
}

export function equipmentPackName(chave: string): string {
  return chave.charAt(0) + chave.slice(1).toLowerCase();
}

export interface Appearance {
  idade: string;
  alturaM: number | null;
  pesoKg: number | null;
  olhos: string;
  pele: string;
  cabelo: string;
  descricao: string;
}

export const EMPTY_APPEARANCE: Appearance = {
  idade: '',
  alturaM: null,
  pesoKg: null,
  olhos: '',
  pele: '',
  cabelo: '',
  descricao: '',
};

export const MAX_AGE_LENGTH = 30;
export const MAX_APPEARANCE_TRAIT_LENGTH = 40;
export const MAX_APPEARANCE_DESCRIPTION_LENGTH = 2000;
export const MAX_HEIGHT_M = 99.99;
export const MAX_CHARACTER_WEIGHT_KG = 9999.99;

export interface CarriedLoad {
  equipamentosKg: number;
  itensKg: number;
  moedasKg: number;
  totalKg: number;
  capacidadeKg: number;
  limiteParaEmpurrarKg: number;
  semPeso: number;
  acimaDaCapacidade: boolean;
  nivel?: LoadLevel;
}

export type LoadLevel = 'NORMAL' | 'SOBRECARGA' | 'SOBRECARGA_PESADA';

export const LOAD_LEVEL_LABEL: Record<LoadLevel, string> = {
  NORMAL: 'Carga normal',
  SOBRECARGA: 'Sobrecarga',
  SOBRECARGA_PESADA: 'Sobrecarga pesada',
};

export function loadLevel(load: CarriedLoad): LoadLevel {
  if (load.totalKg > load.limiteParaEmpurrarKg) return 'SOBRECARGA_PESADA';
  return load.totalKg > load.capacidadeKg ? 'SOBRECARGA' : 'NORMAL';
}

export function loadChangeMessage(name: string, load: CarriedLoad): string {
  const level = loadLevel(load);
  const excess = (limit: number) => formatWeight(Math.round((load.totalKg - limit) * 100) / 100);
  if (level === 'SOBRECARGA_PESADA') {
    return `${name} está com sobrecarga pesada: ${excess(load.limiteParaEmpurrarKg)} acima do limite para empurrar ou arrastar.`;
  }
  if (level === 'SOBRECARGA') {
    return `${name} está com sobrecarga: ${excess(load.capacidadeKg)} acima da capacidade de carga.`;
  }
  return `${name} voltou a carregar um peso normal.`;
}

const WEIGHT_PER_COIN_KG = 0.01;
const CARRYING_CAPACITY_PER_STRENGTH_KG = 7.5;
const roundKg = (kg: number) => Math.round(kg * 100) / 100;

export function carriedLoad(character: Character): CarriedLoad {
  const equipment = character.equipamentos ?? [];
  const items = character.items ?? [];
  const equipamentosKg = equipment.reduce((sum, entry) => sum + (entry.pesoKg ?? 0), 0);
  const itensKg = items.reduce((sum, item) => sum + (itemTotalWeight(item) ?? 0), 0);
  const coins = COINS.reduce((sum, { field }) => sum + (character[field] ?? 0), 0);
  const moedasKg = coins * WEIGHT_PER_COIN_KG;
  const totalKg = roundKg(equipamentosKg + itensKg + moedasKg);
  const capacidadeKg = character.attributes.forca * CARRYING_CAPACITY_PER_STRENGTH_KG;
  return {
    equipamentosKg: roundKg(equipamentosKg),
    itensKg: roundKg(itensKg),
    moedasKg: roundKg(moedasKg),
    totalKg,
    capacidadeKg,
    limiteParaEmpurrarKg: capacidadeKg * 2,
    semPeso:
      equipment.filter((entry) => entry.pesoKg == null).length + items.filter((item) => item.pesoKg == null).length,
    acimaDaCapacidade: totalKg > capacidadeKg,
  };
}

export interface Character {  id?: string;
  ownerId?: string;
  name: string;
  kind: CharacterKind;
  level: number;
  hpMax: number;
  hpCurrent: number;
  armorClass: number;
  vidaTemporaria?: number;
  deslocamento?: number;
  inspiracao?: boolean;
  sucessosContraMorte?: number;
  falhasContraMorte?: number;
  idiomas?: string[];
  proficienciasFerramentas?: string[];
  proficienciasArmas?: string[];
  proficienciasArmaduras?: string[];
  antecedente?: string;
  tracosPersonalidade?: string;
  ideais?: string;
  vinculos?: string;
  defeitos?: string;
  percepcaoPassiva?: number;
  deslocamentosAdicionais?: AdditionalMovement[];
  moedasCobre?: number;
  moedasPrata?: number;
  moedasElectro?: number;
  moedasOuro?: number;
  moedasPlatina?: number;
  pacoteEquipamento?: string | null;
  caAdicional?: number;
  bonusIniciativa?: number;
  moedasRoladas?: boolean;
  classeArmaduraTotal?: number;
  itensDoPacote?: SheetItem[];
  attributes: Attributes;
  rolagensDeAtributos?: AttributeRollDice[];
  backstory?: string;
  /** usado pela IA para incorporar o NPC no chat da mesa */
  personalityPrompt?: string;
  avatarUrl?: string;
  createdAt?: string;

  /** Perícias com proficiência marcada */
  skills?: SkillBonuses;

  equipamentos?: Equipment[];

  /** Lista de magias do personagem */
  spells?: Spell[];

  /** Slots de magia disponíveis por círculo */
  spellSlots?: SpellSlots;

  /** Espaços de magia ainda disponíveis por círculo */
  spellSlotsCurrent?: SpellSlots;

  classes?: ClassEntry[];
  habilidades?: Ability[];
  talentos?: Ability[];
  raca?: string;
  alinhamento?: string;
  habilidadesRaca?: Ability[];
  proficiencyBonus?: number;
  savingThrows?: AttributeBonuses;
  items?: SheetItem[];
  aparencia?: Appearance;
  carga?: CarriedLoad;
  fotoAtualizadaEm?: string | null;
}

export type SheetSection = 'personagem' | 'atributos' | 'habilidades' | 'equipamento' | 'magias' | 'aparencia';

export type SheetTab = SheetSection | 'rolagens';

export const SHEET_SECTION_FIELDS: Record<SheetSection, ReadonlyArray<keyof Character>> = {
  personagem: [
    'name',
    'kind',
    'classes',
    'raca',
    'alinhamento',
    'antecedente',
    'tracosPersonalidade',
    'ideais',
    'vinculos',
    'defeitos',
    'backstory',
    'personalityPrompt',
    'avatarUrl',
  ],
  atributos: [
    'hpMax',
    'hpCurrent',
    'vidaTemporaria',
    'armorClass',
    'caAdicional',
    'bonusIniciativa',
    'deslocamento',
    'deslocamentosAdicionais',
    'inspiracao',
    'sucessosContraMorte',
    'falhasContraMorte',
    'proficiencyBonus',
    'attributes',
    'savingThrows',
    'skills',
  ],
  habilidades: [
    'habilidades',
    'habilidadesRaca',
    'talentos',
    'idiomas',
    'proficienciasFerramentas',
    'proficienciasArmas',
    'proficienciasArmaduras',
  ],
  equipamento: ['equipamentos', 'items', 'moedasCobre', 'moedasPrata', 'moedasElectro', 'moedasOuro', 'moedasPlatina'],
  magias: ['spells', 'spellSlots', 'spellSlotsCurrent'],
  aparencia: ['aparencia'],
};

export const SHEET_SECTIONS = Object.keys(SHEET_SECTION_FIELDS) as SheetSection[];

export const sheetSection = (character: Character, section: SheetSection): Partial<Character> =>
  Object.fromEntries(SHEET_SECTION_FIELDS[section].map((field) => [field, character[field]]));

export const SHEET_TAB_LABEL: Record<SheetTab, string> = {
  personagem: 'Personagem',
  atributos: 'Atributos',
  habilidades: 'Habilidades',
  equipamento: 'Equipamento',
  magias: 'Magias',
  rolagens: 'Rolagens',
  aparencia: 'Aparência',
};

export const SHEET_TABS: SheetTab[] = ['personagem', 'atributos', 'habilidades', 'equipamento', 'magias', 'rolagens', 'aparencia'];

export const DEATH_SAVE_MARKS = 3;
export const MAX_ATTRIBUTE_ROLLS = 3;
export const MAX_PROFICIENCY_ENTRIES = 30;
export const MAX_PROFICIENCY_ENTRY_LENGTH = 60;
export const STANDARD_LANGUAGES = [
  'Comum',
  'Anão',
  'Élfico',
  'Gigante',
  'Gnômico',
  'Goblin',
  'Halfling',
  'Orc',
  'Abissal',
  'Celestial',
  'Dracônico',
  'Dialeto Subterrâneo',
  'Infernal',
  'Primordial',
  'Silvestre',
  'Subcomum',
] as const;

export const MAX_BACKGROUND_LENGTH = 60;
export const MAX_PERSONALITY_LENGTH = 1000;

export type PersonalityKey = 'tracosPersonalidade' | 'ideais' | 'vinculos' | 'defeitos';

export const PERSONALITY_FIELDS: ReadonlyArray<{ key: PersonalityKey; label: string; placeholder: string }> = [
  { key: 'tracosPersonalidade', label: 'Traços de personalidade', placeholder: 'ex: Sempre tenho uma piada pronta, mesmo nas horas erradas.' },
  { key: 'ideais', label: 'Ideais', placeholder: 'ex: Liberdade. Correntes foram feitas para ser quebradas.' },
  { key: 'vinculos', label: 'Vínculos', placeholder: 'ex: Devo minha vida ao sacerdote que me acolheu.' },
  { key: 'defeitos', label: 'Defeitos', placeholder: 'ex: Não resisto a uma aposta, por pior que seja.' },
];

export type ProficiencyListKey = 'idiomas' | 'proficienciasFerramentas' | 'proficienciasArmas' | 'proficienciasArmaduras';

export const PROFICIENCY_LISTS: ReadonlyArray<{ key: ProficiencyListKey; label: string; placeholder: string; empty: string }> = [
  { key: 'idiomas', label: 'Idiomas', placeholder: 'ex: Élfico', empty: 'Nenhum idioma na ficha.' },
  { key: 'proficienciasFerramentas', label: 'Ferramentas', placeholder: 'ex: Ferramentas de ladrão', empty: 'Nenhuma ferramenta na ficha.' },
  { key: 'proficienciasArmas', label: 'Armas', placeholder: 'ex: Armas simples', empty: 'Nenhuma arma na ficha.' },
  { key: 'proficienciasArmaduras', label: 'Armaduras', placeholder: 'ex: Armaduras leves', empty: 'Nenhuma armadura na ficha.' },
];
export const MAX_SPELL_SLOTS = 20;
export const SPELL_CIRCLES = ['1', '2', '3', '4', '5', '6', '7', '8', '9'];
export const MAX_ITEMS = 50;
export const MAX_ITEM_LENGTH = 100;
export const MAX_CLASS_LENGTH = 60;
export const MAX_CLASSES = 10;
export const MAX_CLASS_LEVEL = 20;
export const MAX_RACE_LENGTH = 60;
export const MAX_ALIGNMENT_LENGTH = 60;
export const MAX_ABILITIES = 30;
export const MAX_ABILITY_NAME_LENGTH = 100;
export const MAX_ABILITY_DESCRIPTION_LENGTH = 1000;
export const MAX_EQUIPMENT = 30;
export const MAX_EQUIPMENT_NAME_LENGTH = 100;
export const MAX_EQUIPMENT_PROPERTIES_LENGTH = 200;
export const MAX_EQUIPMENT_ARMOR_CLASS = 30;
export const DAMAGE_DICE_PATTERN = /^([1-9]|1[0-9]|20)d(4|6|8|10|12|20|100)$/;
export const DEFAULT_PROFICIENCY_BONUS = 2;
export const PASSIVE_PERCEPTION_BASE = 10;

export const ATTRIBUTE_KEYS: (keyof Attributes)[] = [
  'forca',
  'destreza',
  'constituicao',
  'inteligencia',
  'sabedoria',
  'carisma',
];

export const ATTRIBUTE_LABEL: Record<keyof Attributes, string> = {
  forca: 'Força',
  destreza: 'Destreza',
  constituicao: 'Constituição',
  inteligencia: 'Inteligência',
  sabedoria: 'Sabedoria',
  carisma: 'Carisma',
};

export const ALL_KINDS: CharacterKind[] = ['PLAYER', 'NPC_FRIENDLY', 'MONSTER', 'BOSS'];

export const KINDS_BY_ROLE: Record<'MESTRE' | 'JOGADOR', CharacterKind[]> = {
  JOGADOR: ['PLAYER'],
  MESTRE: ['NPC_FRIENDLY', 'MONSTER', 'BOSS'],
};

export const EMPTY_ATTRIBUTES: Attributes = {
  forca: 10,
  destreza: 10,
  constituicao: 10,
  inteligencia: 10,
  sabedoria: 10,
  carisma: 10,
};

export const EMPTY_SPELL_SLOTS: SpellSlots = {
  '1': 0, '2': 0, '3': 0, '4': 0, '5': 0,
  '6': 0, '7': 0, '8': 0, '9': 0,
};

export const KIND_LABEL: Record<CharacterKind, string> = {
  PLAYER: 'Jogador',
  NPC_FRIENDLY: 'NPC Aliado',
  MONSTER: 'Monstro',
  BOSS: 'Chefe de Fase',
};

export const SKILL_LABEL: Record<SkillKey, string> = {
  acrobacia: 'Acrobacia',
  arcanismo: 'Arcanismo',
  atletismo: 'Atletismo',
  atuacao: 'Atuação',
  enganacao: 'Enganação',
  furtividade: 'Furtividade',
  historia: 'História',
  intuicao: 'Intuição',
  intimidacao: 'Intimidação',
  investigacao: 'Investigação',
  lidarComAnimais: 'Lidar com Animais',
  medicina: 'Medicina',
  natureza: 'Natureza',
  percepcao: 'Percepção',
  persuasao: 'Persuasão',
  prestidigitacao: 'Prestidigitação',
  religiao: 'Religião',
  sobrevivencia: 'Sobrevivência',
};

/** Atributo base de cada perícia (D&D 5e) */
export const SKILL_ATTRIBUTE: Record<SkillKey, keyof Attributes> = {
  acrobacia: 'destreza',
  arcanismo: 'inteligencia',
  atletismo: 'forca',
  atuacao: 'carisma',
  enganacao: 'carisma',
  furtividade: 'destreza',
  historia: 'inteligencia',
  intuicao: 'sabedoria',
  intimidacao: 'carisma',
  investigacao: 'inteligencia',
  lidarComAnimais: 'sabedoria',
  medicina: 'sabedoria',
  natureza: 'inteligencia',
  percepcao: 'sabedoria',
  persuasao: 'carisma',
  prestidigitacao: 'destreza',
  religiao: 'inteligencia',
  sobrevivencia: 'sabedoria',
};

export function totalClassLevel(classes: ClassEntry[]): number {
  return classes.reduce((sum, entry) => sum + entry.nivel, 0);
}

export function formatClasses(classes: ClassEntry[]): string {
  return classes
    .map((entry) => `${entry.classe}${entry.subclasse ? ` (${entry.subclasse})` : ''} ${entry.nivel}`)
    .join(' / ');
}

export function totalSpellSlots(character: Character, circle: string): number {
  return character.spellSlots?.[circle] ?? 0;
}

export function remainingSpellSlots(character: Character, circle: string): number {
  const total = totalSpellSlots(character, circle);
  return Math.min(total, character.spellSlotsCurrent?.[circle] ?? total);
}

/** Modificador padrão D&D: (atributo - 10) / 2, arredondado para baixo */
export function attributeModifier(score: number): number {
  return Math.floor((score - 10) / 2);
}

export function equipmentDetails(equipment: Equipment): string[] {
  return [
    equipment.dano ? `Dano ${[equipment.dano, equipment.tipoDano?.toLowerCase()].filter(Boolean).join(' ')}` : null,
    equipment.atributo ? `Base: ${ATTRIBUTE_LABEL[equipment.atributo]}` : null,
    equipment.classeArmadura != null ? `CA ${equipment.classeArmadura}` : null,
    equipment.propriedades || null,
    equipment.maestria ? `Maestria: ${equipment.maestria}` : null,
    equipment.pesoKg != null ? formatWeight(equipment.pesoKg) : null,
  ].filter((detail): detail is string => detail !== null);
}

export function parseDamageDice(dano: string | null | undefined): { quantidade: number; lados: number } | null {
  const match = dano?.trim().toLowerCase().match(DAMAGE_DICE_PATTERN);
  return match ? { quantidade: Number(match[1]), lados: Number(match[2]) } : null;
}

export function passivePerception(character: Character): number {
  return PASSIVE_PERCEPTION_BASE + skillRollModifier(character, 'percepcao');
}

export function attributeRollModifier(character: Character, attribute: keyof Attributes): number {
  return attributeModifier(character.attributes[attribute]) + (character.savingThrows?.[attribute] ?? 0);
}

export function skillRollModifier(character: Character, skill: SkillKey): number {
  return attributeModifier(character.attributes[SKILL_ATTRIBUTE[skill]]) + (character.skills?.[skill] ?? 0);
}

export function formatModifier(value: number): string {
  return value >= 0 ? `+${value}` : String(value);
}

export const ATTRIBUTE_DICE_PER_ROLL = 4;
const MIN_ROLLED_ATTRIBUTE = 8;

export type AttributeRollDice = Record<keyof Attributes, number[]>;

export function rollAttributeDice(): number[] {
  return Array.from({ length: ATTRIBUTE_DICE_PER_ROLL }, () => Math.floor(Math.random() * 6) + 1);
}

export function attributeFromDice(dice: number[]): number {
  const kept = [...dice].sort((a, b) => b - a).slice(0, ATTRIBUTE_DICE_PER_ROLL - 1);
  return Math.max(MIN_ROLLED_ATTRIBUTE, kept.reduce((sum, die) => sum + die, 0));
}
