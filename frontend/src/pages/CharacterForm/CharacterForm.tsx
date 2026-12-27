import { KeyboardEvent, useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { characterService } from '../../services/characterService';
import { tableService } from '../../services/tableService';
import { useSession } from '../../context/SessionContext';
import { GameTable, TABLE_STATUS_LABEL } from '../../types/table';
import LoadError from '../../components/LoadError';
import CheckList from '../../components/ui/CheckList';
import { useConfirm } from '../../components/ui/Confirm';
import { useToast } from '../../components/ui/Toast';
import Select from '../../components/ui/Select';
import NumberInput from '../../components/ui/NumberInput';
import SwipeTabs from '../../components/ui/SwipeTabs';
import TextListEditor from './TextListEditor';
import AbilityListEditor from './AbilityListEditor';
import AdditionalMovementsEditor from './AdditionalMovementsEditor';
import EquipmentPackPicker from './EquipmentPackPicker';
import SpellEditor from './SpellEditor';
import EquipmentNameField from './EquipmentNameField';
import HitPointRolls from '../../components/sheet/HitPointRolls';
import CoinRolls from '../../components/sheet/CoinRolls';
import SheetRollHistory from '../../components/sheet/SheetRollHistory';
import SpellDetails from '../../components/sheet/SpellDetails';
import CharacterPhoto from '../../components/sheet/CharacterPhoto';
import { useUnsavedChanges } from '../../hooks/useUnsavedChanges';
import { spellCatalogService } from '../../services/spellCatalogService';
import { equipmentCatalogService } from '../../services/equipmentCatalogService';
import {
  attributeModifier,
  attributeRollModifier,
  ATTRIBUTE_KEYS,
  ATTRIBUTE_LABEL,
  Attributes,
  Character,
  ClassEntry,
  DAMAGE_DICE_PATTERN,
  COINS,
  DEATH_SAVE_MARKS,
  MAX_COINS,
  DEFAULT_HIT_DIE,
  HIT_DICE,
  MAX_ATTRIBUTE_ROLLS,
  MAX_BACKGROUND_LENGTH,
  MAX_EXTRA_ARMOR_CLASS,
  MAX_INITIATIVE_BONUS,
  MIN_INITIATIVE_BONUS,
  MAX_MOVEMENT,
  MAX_PERSONALITY_LENGTH,
  MAX_PROFICIENCY_ENTRIES,
  PERSONALITY_FIELDS,
  MAX_PROFICIENCY_ENTRY_LENGTH,
  PROFICIENCY_LISTS,
  STANDARD_LANGUAGES,
  DEFAULT_PROFICIENCY_BONUS,
  EMPTY_ATTRIBUTES,
  EMPTY_SPELL_SLOTS,
  CatalogEquipment,
  Equipment,
  equipmentDetails,
  equipmentFromCatalog,
  MAX_EQUIPMENT_DAMAGE_TYPE_LENGTH,
  MAX_EQUIPMENT_WEIGHT_KG,
  EQUIPMENT_TYPE_LABEL,
  EquipmentType,
  WEAPON_MASTERIES,
  WeaponMastery,
  formatModifier,
  KIND_LABEL,
  KINDS_BY_ROLE,
  ALL_KINDS,
  MAX_ALIGNMENT_LENGTH,
  MAX_CLASS_LENGTH,
  MAX_CLASS_LEVEL,
  MAX_CLASSES,
  MAX_EQUIPMENT,
  MAX_EQUIPMENT_ARMOR_CLASS,
  MAX_EQUIPMENT_NAME_LENGTH,
  MAX_EQUIPMENT_PROPERTIES_LENGTH,
  MAX_ITEM_LENGTH,
  MAX_ITEM_QUANTITY,
  Appearance,
  carriedLoad,
  LoadLevel,
  loadChangeMessage,
  loadLevel,
  EMPTY_APPEARANCE,
  MAX_AGE_LENGTH,
  MAX_APPEARANCE_DESCRIPTION_LENGTH,
  MAX_APPEARANCE_TRAIT_LENGTH,
  MAX_CHARACTER_WEIGHT_KG,
  MAX_HEIGHT_M,
  MAX_ITEMS,
  itemFromCatalog,
  itemTotalWeight,
  formatWeight,
  sameItem,
  SheetItem,
  MAX_PROFICIENCY_BONUS,
  MAX_RACE_LENGTH,
  MAX_SPELL_SLOTS,
  passivePerception,
  remainingSpellSlots,
  rollAttributeDice,
  attributeFromDice,
  AttributeRollDice,
  totalClassLevel,
  SHEET_SECTIONS,
  SHEET_TAB_LABEL,
  SHEET_TABS,
  sheetSection,
  SheetSection,
  SheetTab,
  SKILL_ATTRIBUTE,
  SKILL_LABEL,
  skillRollModifier,
  SkillKey,
  Spell,
  SPELL_CIRCLES,
  spellFromCatalog,
  totalSpellSlots,
} from '../../types/character';
import './CharacterForm.css';

const ALL_SKILLS = Object.keys(SKILL_LABEL) as SkillKey[];

const EMPTY_SPELL: Spell = { name: '', level: 0, description: '' };

const newClassEntry = (nivel = 1): ClassEntry => ({
  classe: '',
  subclasse: '',
  nivel,
  dadoVida: DEFAULT_HIT_DIE,
  dadosVidaDisponiveis: nivel,
});

const EQUIPMENT_TYPES: EquipmentType[] = ['ARMA', 'ARMADURA'];

const NEW_EQUIPMENT: Equipment = {
  tipo: 'ARMA',
  nome: '',
  dano: '',
  atributo: null,
  classeArmadura: null,
  propriedades: '',
  tipoDano: '',
  maestria: null,
  pesoKg: null,
  catalogKey: null,
  editada: false,
};

const APPEARANCE_TRAITS: ReadonlyArray<{ key: 'olhos' | 'pele' | 'cabelo'; label: string; placeholder: string }> = [
  { key: 'olhos', label: 'Olhos', placeholder: 'ex: Verdes' },
  { key: 'pele', label: 'Pele', placeholder: 'ex: Morena' },
  { key: 'cabelo', label: 'Cabelo', placeholder: 'ex: Ruivo, trançado' },
];

const NEW_ITEM: SheetItem = { nome: '', quantidade: 1, pesoKg: null, catalogKey: null, editado: false };

const EMPTY_CHARACTER: Character = {
  name: '',
  kind: 'PLAYER',
  level: 1,
  hpMax: 10,
  hpCurrent: 10,
  armorClass: 10,
  attributes: { ...EMPTY_ATTRIBUTES },
  backstory: '',
  personalityPrompt: '',
  skills: {},
  equipamentos: [],
  spells: [],
  spellSlots: { ...EMPTY_SPELL_SLOTS },
  classes: [newClassEntry()],
  habilidades: [],
  talentos: [],
  raca: '',
  alinhamento: '',
  habilidadesRaca: [],
  proficiencyBonus: DEFAULT_PROFICIENCY_BONUS,
  savingThrows: {},
  items: [],
  aparencia: { ...EMPTY_APPEARANCE },
  inspiracao: false,
  sucessosContraMorte: 0,
  falhasContraMorte: 0,
  idiomas: [],
  proficienciasFerramentas: [],
  proficienciasArmas: [],
  proficienciasArmaduras: [],
  antecedente: '',
  tracosPersonalidade: '',
  ideais: '',
  vinculos: '',
  defeitos: '',
  deslocamentosAdicionais: [],
  caAdicional: 0,
  bonusIniciativa: 0,
  moedasCobre: 0,
  moedasPrata: 0,
  moedasElectro: 0,
  moedasOuro: 0,
  moedasPlatina: 0,
};

const ABILITY_FIELDS = ['habilidades', 'habilidadesRaca', 'talentos'] as const;

const TEXT_FIELDS = [
  'raca',
  'alinhamento',
  'antecedente',
  'tracosPersonalidade',
  'ideais',
  'vinculos',
  'defeitos',
  'backstory',
  'personalityPrompt',
] as const;

const normalizeSheet = (data: Partial<Character>): Partial<Character> => {
  const normalized: Partial<Character> = { ...data };
  if ('vidaTemporaria' in data) normalized.vidaTemporaria = data.vidaTemporaria ?? undefined;
  if ('deslocamento' in data) normalized.deslocamento = data.deslocamento ?? undefined;
  TEXT_FIELDS.forEach((field) => {
    if (field in data) normalized[field] = data[field] ?? '';
  });
  ABILITY_FIELDS.forEach((field) => {
    if (field in data) normalized[field] = data[field] ?? [];
  });
  if ('classes' in data) {
    const loaded = (data.classes ?? []).map((entry) => ({ ...entry, subclasse: entry.subclasse ?? '' }));
    normalized.classes = loaded.length > 0 ? loaded : [newClassEntry(Math.min(MAX_CLASS_LEVEL, data.level ?? 1))];
  }
  if ('equipamentos' in data) normalized.equipamentos = data.equipamentos ?? [];
  if ('aparencia' in data) {
    const loaded = data.aparencia ?? EMPTY_APPEARANCE;
    normalized.aparencia = {
      idade: loaded.idade ?? '',
      alturaM: loaded.alturaM ?? null,
      pesoKg: loaded.pesoKg ?? null,
      olhos: loaded.olhos ?? '',
      pele: loaded.pele ?? '',
      cabelo: loaded.cabelo ?? '',
      descricao: loaded.descricao ?? '',
    };
  }
  if ('spellSlots' in data) normalized.spellSlots = { ...EMPTY_SPELL_SLOTS, ...(data.spellSlots ?? {}) };
  return normalized;
};

const sectionJson = (character: Character, section: SheetSection) => JSON.stringify(sheetSection(character, section));

type TabStatus = 'loading' | 'loaded' | 'error';

const allTabsLoaded = (): Partial<Record<SheetTab, TabStatus>> =>
  Object.fromEntries(SHEET_TABS.map((tab) => [tab, 'loaded']));

interface CharacterEditorProps {
  id?: string;
  initialCharacter?: Character;
  embedded?: boolean;
  onSaved: (saved: Character) => void;
  onCancel: () => void;
}

export function CharacterEditor({ id, initialCharacter, embedded = false, onSaved, onCancel }: CharacterEditorProps) {
  const { role, userId } = useSession();
  const confirm = useConfirm();
  const kindsOfActiveRole = KINDS_BY_ROLE[role === 'MESTRE' ? 'MESTRE' : 'JOGADOR'];
  const allowedKinds = embedded ? kindsOfActiveRole : ALL_KINDS;
  const preloaded = !id || Boolean(initialCharacter);
  const [form, setForm] = useState<Character>(() =>
    initialCharacter
      ? ({ ...EMPTY_CHARACTER, ...normalizeSheet(initialCharacter) } as Character)
      : { ...EMPTY_CHARACTER, kind: kindsOfActiveRole[0] },
  );
  const [baseline, setBaseline] = useState<Character>(form);
  const [tab, setTab] = useState<SheetTab>('personagem');
  const [tabStatus, setTabStatus] = useState<Partial<Record<SheetTab, TabStatus>>>(() =>
    preloaded ? allTabsLoaded() : {},
  );
  const [tabErrors, setTabErrors] = useState<Partial<Record<SheetTab, string>>>({});
  const [rollData, setRollData] = useState<Partial<Character> | null>(null);
  const requestedTabs = useRef(new Set<SheetTab>());
  const [newItem, setNewItem] = useState<SheetItem>({ ...NEW_ITEM });
  const [restoringItem, setRestoringItem] = useState<number | null>(null);
  const [itemError, setItemError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [pendingPhoto, setPendingPhoto] = useState<Blob | null>(null);
  const pendingPhotoRef = useRef<Blob | null>(null);
  const [newSpell, setNewSpell] = useState<Spell>({ ...EMPTY_SPELL });
  const [newSpellSlots, setNewSpellSlots] = useState(1);
  const [newCantrip, setNewCantrip] = useState<Spell>({ ...EMPTY_SPELL });
  const [editingSpell, setEditingSpell] = useState<number | null>(null);
  const [restoringSpell, setRestoringSpell] = useState<number | null>(null);
  const [spellError, setSpellError] = useState<string | null>(null);
  const [newEquipment, setNewEquipment] = useState<Equipment>({ ...NEW_EQUIPMENT });
  const [restoringEquipment, setRestoringEquipment] = useState<number | null>(null);
  const [equipmentError, setEquipmentError] = useState<string | null>(null);
  const [myTables, setMyTables] = useState<GameTable[]>([]);
  const [linkedTableIds, setLinkedTableIds] = useState<string[]>([]);
  const [selectedTableIds, setSelectedTableIds] = useState<string[]>([]);
  const [tablesLoading, setTablesLoading] = useState(false);
  const [tablesError, setTablesError] = useState<string | null>(null);
  const [lastRollId, setLastRollId] = useState<string | null>(null);
  const [attributeRolls, setAttributeRolls] = useState<AttributeRollDice[]>([]);
  const attributeRollsLeft = MAX_ATTRIBUTE_ROLLS - attributeRolls.length;
  const { notify } = useToast();

  const absorb = useCallback((data: Partial<Character>) => {
    const normalized = normalizeSheet(data);
    setForm((current) => ({ ...current, ...normalized }));
    setBaseline((current) => ({ ...current, ...normalized }));
  }, []);

  const loadTab = useCallback(
    (target: SheetTab, retry = false) => {
      if (!id || preloaded) return;
      if (requestedTabs.current.has(target) && !retry) return;
      requestedTabs.current.add(target);
      setTabStatus((current) => ({ ...current, [target]: 'loading' }));
      characterService
        .getSection(id, target)
        .then((data) => {
          if (target === 'rolagens') setRollData(data);
          else absorb(data);
          setTabStatus((current) => ({ ...current, [target]: 'loaded' }));
        })
        .catch((e: unknown) => {
          requestedTabs.current.delete(target);
          setTabErrors((current) => ({
            ...current,
            [target]: e instanceof Error ? e.message : 'Erro ao carregar esta aba da ficha.',
          }));
          setTabStatus((current) => ({ ...current, [target]: 'error' }));
        });
    },
    [id, preloaded, absorb],
  );

  useEffect(() => loadTab(tab), [tab, loadTab]);

  useEffect(() => {
    if (tab !== 'aparencia') return;
    loadTab('atributos');
    loadTab('equipamento');
  }, [tab, loadTab]);

  const loadRollHistory = useCallback(() => characterService.rollHistory(String(id)), [id]);
  const loadPhoto = useCallback(() => characterService.photo(String(id)), [id]);
  const savePhoto = useCallback((photo: Blob) => characterService.savePhoto(String(id), photo), [id]);
  const removePhoto = useCallback(() => characterService.removePhoto(String(id)), [id]);
  const loadPendingPhoto = useCallback(() => Promise.resolve(pendingPhotoRef.current), []);
  const keepPendingPhoto = useCallback(async (photo: Blob) => {
    pendingPhotoRef.current = photo;
    setPendingPhoto(photo);
  }, []);
  const discardPendingPhoto = useCallback(async () => {
    pendingPhotoRef.current = null;
    setPendingPhoto(null);
  }, []);

  const showTableLinks = !embedded && role === 'MESTRE' && form.kind !== 'PLAYER';

  useEffect(() => {
    if (embedded || role !== 'MESTRE') return;
    setTablesLoading(true);
    setTablesError(null);
    tableService
      .list()
      .then((tables) => {
        const mine = tables.filter((t) => String(t.masterId) === String(userId) && t.status !== 'ENCERRADA');
        const linked = id
          ? mine.flatMap((t) => (t.id && t.npcIds.map(String).includes(String(id)) ? [t.id] : []))
          : [];
        setMyTables(mine);
        setLinkedTableIds(linked);
        setSelectedTableIds(linked);
      })
      .catch((e: unknown) => setTablesError(e instanceof Error ? e.message : 'Erro ao carregar suas mesas.'))
      .finally(() => setTablesLoading(false));
  }, [embedded, role, userId, id]);

  const dirtySections = SHEET_SECTIONS.filter(
    (section) => tabStatus[section] === 'loaded' && sectionJson(form, section) !== sectionJson(baseline, section),
  );
  const linksChanged =
    showTableLinks &&
    (selectedTableIds.length !== linkedTableIds.length || selectedTableIds.some((t) => !linkedTableIds.includes(t)));
  const dirty = dirtySections.length > 0 || linksChanged;

  useUnsavedChanges(dirty && !saving);

  useEffect(() => {
    if (!dirty || saving) return;
    const warn = (event: BeforeUnloadEvent) => event.preventDefault();
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty, saving]);

  const cancel = async () => {
    if (
      dirty &&
      !(await confirm({
        title: 'Descartar alterações?',
        message: 'As alterações desta ficha ainda não foram salvas e serão perdidas.',
        confirmLabel: 'Descartar',
        cancelLabel: 'Continuar editando',
        danger: true,
      }))
    ) {
      return;
    }
    onCancel();
  };

  const isNpcOrMonster = form.kind !== 'PLAYER';
  const legacyKind = !allowedKinds.includes(form.kind);
  const kindOptions = legacyKind ? [form.kind, ...allowedKinds] : allowedKinds;
  const items = form.items ?? [];
  const trimmedNewItem = newItem.nome.trim();
  const newItemWeight = newItem.pesoKg ?? null;
  const newItemWeightInvalid =
    newItemWeight !== null &&
    (!Number.isFinite(newItemWeight) || newItemWeight < 0 || newItemWeight > MAX_EQUIPMENT_WEIGHT_KG);
  const newItemQuantityInvalid =
    !Number.isInteger(newItem.quantidade) || newItem.quantidade < 1 || newItem.quantidade > MAX_ITEM_QUANTITY;
  const canAddItem =
    trimmedNewItem.length > 0 && !newItemWeightInvalid && !newItemQuantityInvalid && items.length < MAX_ITEMS;
  const rollCharacter: Character = rollData ? { ...form, ...rollData } : form;

  const setField = <K extends keyof Character>(key: K, value: Character[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const setDeathSaves = (key: 'sucessosContraMorte' | 'falhasContraMorte', mark: number, checked: boolean) =>
    setField(key, checked ? mark + 1 : mark);

  const applyRolledCharacter = (rolled: Character, rollId: string) => {
    const merge = (current: Character): Character => ({
      ...current,
      hpMax: rolled.hpMax,
      hpCurrent: rolled.hpCurrent,
      moedasRoladas: rolled.moedasRoladas,
      ...Object.fromEntries(COINS.map(({ field }) => [field, rolled[field] ?? 0])),
      classes: (current.classes ?? []).map((entry, index) => ({
        ...entry,
        dadosVidaDisponiveis: rolled.classes?.[index]?.dadosVidaDisponiveis ?? entry.dadosVidaDisponiveis,
      })),
    });
    setForm(merge);
    setBaseline(merge);
    setRollData((current) =>
      current
        ? {
            ...current,
            hpMax: rolled.hpMax,
            hpCurrent: rolled.hpCurrent,
            classes: rolled.classes,
            moedasRoladas: rolled.moedasRoladas,
          }
        : current,
    );
    setLastRollId(rollId);
  };

  const applyPackResult = (updated: Character) => {
    const merge = (current: Character): Character => ({
      ...current,
      items: updated.items ?? [],
      pacoteEquipamento: updated.pacoteEquipamento ?? null,
      itensDoPacote: updated.itensDoPacote ?? [],
    });
    setForm(merge);
    setBaseline(merge);
    notify('Pacote aplicado na ficha.', 'success');
  };

  const clearDeathSaves = () =>
    setForm((prev) => ({ ...prev, sucessosContraMorte: 0, falhasContraMorte: 0 }));

  const setAttribute = (key: keyof Attributes, value: number) =>
    setForm((prev) => ({ ...prev, attributes: { ...prev.attributes, [key]: value } }));

  const modifierFor = (key: keyof Attributes) => formatModifier(attributeModifier(form.attributes[key]));

  const defaultBonus = form.proficiencyBonus ?? DEFAULT_PROFICIENCY_BONUS;

  const toggleBonus = <K extends string>(bonuses: Partial<Record<K, number>>, key: K) => {
    const { [key]: removed, ...rest } = bonuses;
    return (removed === undefined ? { ...bonuses, [key]: defaultBonus } : rest) as Partial<Record<K, number>>;
  };

  const clampBonus = (value: number) => Math.min(MAX_PROFICIENCY_BONUS, Math.max(0, Math.trunc(value) || 0));

  const toggleSavingThrow = (key: keyof Attributes) =>
    setField('savingThrows', toggleBonus(form.savingThrows ?? {}, key));

  const setSavingThrowBonus = (key: keyof Attributes, value: number) =>
    setField('savingThrows', { ...(form.savingThrows ?? {}), [key]: clampBonus(value) });

  const classes = form.classes ?? [];
  const hasClasses = classes.length > 0;

  const updateClasses = (next: ClassEntry[]) =>
    setForm((prev) => ({
      ...prev,
      classes: next,
      level: next.length > 0 ? totalClassLevel(next) : prev.level,
    }));

  const addClass = () => {
    if (classes.length >= MAX_CLASSES) return;
    updateClasses([...classes, newClassEntry()]);
  };

  const changeClass = (index: number, changes: Partial<ClassEntry>) =>
    updateClasses(classes.map((entry, i) => (i === index ? { ...entry, ...changes } : entry)));

  const changeClassLevel = (index: number, nivel: number) => {
    const entry = classes[index];
    const gained = Math.max(0, nivel - entry.nivel);
    const available = Math.min(nivel, (entry.dadosVidaDisponiveis ?? entry.nivel) + gained);
    changeClass(index, { nivel, dadosVidaDisponiveis: available });
  };

  const clampClassLevel = (value: number) => Math.min(MAX_CLASS_LEVEL, Math.max(1, Math.trunc(value) || 1));

  const removeClass = (index: number) => updateClasses(classes.filter((_, i) => i !== index));

  const changeNewItem = (changes: Partial<SheetItem>) =>
    setNewItem((current) => ({ ...current, ...changes, editado: current.catalogKey ? true : false }));

  const chooseCatalogItem = (catalog: CatalogEquipment) => setNewItem(itemFromCatalog(catalog));

  const addItem = () => {
    if (!canAddItem) return;
    const entry: SheetItem = {
      nome: trimmedNewItem,
      quantidade: newItem.quantidade,
      pesoKg: newItemWeight,
      catalogKey: newItem.catalogKey ?? null,
      editado: Boolean(newItem.catalogKey && newItem.editado),
    };
    setField('items', [...items, entry]);
    setNewItem({ ...NEW_ITEM });
  };

  const addItemOnEnter = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== 'Enter') return;
    event.preventDefault();
    addItem();
  };

  const changeItemQuantity = (index: number, quantidade: number) =>
    setField(
      'items',
      items.map((item, i) =>
        i === index ? { ...item, quantidade: Math.min(MAX_ITEM_QUANTITY, Math.max(1, Math.trunc(quantidade) || 1)) } : item,
      ),
    );

  const restoreItem = async (index: number) => {
    const current = items[index];
    if (!current?.catalogKey) return;
    setRestoringItem(index);
    setItemError(null);
    try {
      const restored = itemFromCatalog(await equipmentCatalogService.detail(current.catalogKey), current.quantidade);
      setField('items', items.map((item, i) => (i === index ? restored : item)));
    } catch (e: unknown) {
      setItemError(e instanceof Error ? e.message : 'Não foi possível restaurar o item original.');
    } finally {
      setRestoringItem(null);
    }
  };

  const removeItem = (index: number) => setField('items', items.filter((_, i) => i !== index));

  const fromPack = (item: SheetItem) => (form.itensDoPacote ?? []).some((packItem) => sameItem(packItem, item));

  const equipamentos = form.equipamentos ?? [];
  const newEquipmentIsWeapon = newEquipment.tipo === 'ARMA';
  const newEquipmentDamage = (newEquipment.dano ?? '').trim().toLowerCase();
  const newEquipmentDamageInvalid =
    newEquipmentIsWeapon && newEquipmentDamage !== '' && !DAMAGE_DICE_PATTERN.test(newEquipmentDamage);
  const newEquipmentWeight = newEquipment.pesoKg ?? null;
  const newEquipmentWeightInvalid =
    newEquipmentWeight !== null &&
    (!Number.isFinite(newEquipmentWeight) || newEquipmentWeight < 0 || newEquipmentWeight > MAX_EQUIPMENT_WEIGHT_KG);
  const canAddEquipment =
    newEquipment.nome.trim().length > 0 &&
    !newEquipmentDamageInvalid &&
    !newEquipmentWeightInvalid &&
    equipamentos.length < MAX_EQUIPMENT;

  const changeNewEquipment = (changes: Partial<Equipment>) =>
    setNewEquipment((current) => ({ ...current, ...changes, editada: current.catalogKey ? true : false }));

  const changeNewEquipmentType = (tipo: EquipmentType) =>
    setNewEquipment((current) => ({ ...current, tipo, catalogKey: null, editada: false }));

  const chooseCatalogEquipment = (catalog: CatalogEquipment) =>
    setNewEquipment(equipmentFromCatalog(catalog, form.attributes));

  const addEquipment = () => {
    if (!canAddEquipment) return;
    const entry: Equipment = {
      tipo: newEquipment.tipo,
      nome: newEquipment.nome.trim(),
      dano: newEquipmentIsWeapon && newEquipmentDamage ? newEquipmentDamage : null,
      atributo: newEquipmentIsWeapon ? newEquipment.atributo ?? null : null,
      classeArmadura: newEquipmentIsWeapon ? null : newEquipment.classeArmadura ?? null,
      propriedades: newEquipment.propriedades?.trim() || null,
      tipoDano: newEquipmentIsWeapon ? newEquipment.tipoDano?.trim() || null : null,
      maestria: newEquipmentIsWeapon ? newEquipment.maestria ?? null : null,
      pesoKg: newEquipmentWeight,
      catalogKey: newEquipment.catalogKey ?? null,
      editada: Boolean(newEquipment.catalogKey && newEquipment.editada),
    };
    setField('equipamentos', [...equipamentos, entry]);
    setNewEquipment({ ...NEW_EQUIPMENT, tipo: newEquipment.tipo });
  };

  const restoreEquipment = async (index: number) => {
    const current = equipamentos[index];
    if (!current?.catalogKey) return;
    setRestoringEquipment(index);
    setEquipmentError(null);
    try {
      const restored = equipmentFromCatalog(await equipmentCatalogService.detail(current.catalogKey), form.attributes, current);
      setField('equipamentos', equipamentos.map((equipment, i) => (i === index ? restored : equipment)));
    } catch (e: unknown) {
      setEquipmentError(e instanceof Error ? e.message : 'Não foi possível restaurar o equipamento original.');
    } finally {
      setRestoringEquipment(null);
    }
  };

  const removeEquipment = (index: number) =>
    setField('equipamentos', equipamentos.filter((_, i) => i !== index));

  const addEquipmentOnEnter = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== 'Enter') return;
    event.preventDefault();
    addEquipment();
  };

  const rollAllAttributes = () => {
    if (attributeRollsLeft <= 0) return;
    const dice: AttributeRollDice = {
      forca: rollAttributeDice(),
      destreza: rollAttributeDice(),
      constituicao: rollAttributeDice(),
      inteligencia: rollAttributeDice(),
      sabedoria: rollAttributeDice(),
      carisma: rollAttributeDice(),
    };
    const rolled: Attributes = {
      forca: attributeFromDice(dice.forca),
      destreza: attributeFromDice(dice.destreza),
      constituicao: attributeFromDice(dice.constituicao),
      inteligencia: attributeFromDice(dice.inteligencia),
      sabedoria: attributeFromDice(dice.sabedoria),
      carisma: attributeFromDice(dice.carisma),
    };
    setAttributeRolls((previous) => [...previous, dice]);
    setForm((prev) => ({ ...prev, attributes: rolled }));
  };

  const toggleSkill = (skill: SkillKey) => setField('skills', toggleBonus(form.skills ?? {}, skill));

  const setSkillBonus = (skill: SkillKey, value: number) =>
    setField('skills', { ...(form.skills ?? {}), [skill]: clampBonus(value) });

  const skillModifier = (skill: SkillKey): string => formatModifier(skillRollModifier(form, skill));

  const spells = form.spells ?? [];
  const cantrips = spells.flatMap((spell, index) => (spell.level === 0 ? [{ spell, index }] : []));
  const circlesInUse = SPELL_CIRCLES.filter(
    (circle) => totalSpellSlots(form, circle) > 0 || spells.some((spell) => String(spell.level) === circle),
  );
  const circleHasSpells = (circle: string) => spells.some((spell) => String(spell.level) === circle);
  const circleOptions = SPELL_CIRCLES.map((circle) => ({ value: circle, label: `${circle}º círculo` }));

  const withSlotTotal = (character: Character, circle: string, total: number): Character => {
    const oldTotal = totalSpellSlots(character, circle);
    const oldRemaining = remainingSpellSlots(character, circle);
    const remaining = Math.min(total, Math.max(0, oldRemaining + total - oldTotal));
    return {
      ...character,
      spellSlots: { ...(character.spellSlots ?? {}), [circle]: total },
      spellSlotsCurrent: { ...(character.spellSlotsCurrent ?? {}), [circle]: remaining },
    };
  };

  const clampSlots = (value: number, min: number) =>
    Math.min(MAX_SPELL_SLOTS, Math.max(min, Math.trunc(value) || min));

  const setSlotTotal = (circle: string, value: number) =>
    setForm((prev) => withSlotTotal(prev, circle, clampSlots(value, 1)));

  const setSlotRemaining = (circle: string, value: number) =>
    setForm((prev) => ({
      ...prev,
      spellSlotsCurrent: {
        ...(prev.spellSlotsCurrent ?? {}),
        [circle]: Math.min(totalSpellSlots(prev, circle), Math.max(0, Math.trunc(value) || 0)),
      },
    }));

  const restAllSlots = () =>
    setForm((prev) => ({ ...prev, spellSlotsCurrent: { ...(prev.spellSlots ?? {}) } }));

  const removeCircle = (circle: string) =>
    setForm((prev) => withSlotTotal(prev, circle, 0));

  const sheetClasses = (form.classes ?? []).map((entry) => entry.classe.trim()).filter(Boolean);

  const catalogKeysExcept = (index: number | null) =>
    spells.flatMap((spell, i) => (i !== index && spell.catalogKey ? [spell.catalogKey] : []));

  const newSpellCircle = newSpell.level > 0 ? String(newSpell.level) : '';

  const changeNewSpell = (spell: Spell) => {
    if (spell.level > 0 && spell.level !== newSpell.level) {
      setNewSpellSlots(Math.max(1, totalSpellSlots(form, String(spell.level))));
    }
    setNewSpell(spell);
  };

  const chooseSpellCircle = (circle: string) => {
    setNewSpell((current) => ({
      ...current,
      level: circle === '' ? 0 : Number(circle),
      editada: current.catalogKey ? true : current.editada,
      versaoRegras: current.catalogKey ? null : current.versaoRegras,
      desatualizada: false,
    }));
    if (circle !== '') setNewSpellSlots(Math.max(1, totalSpellSlots(form, circle)));
  };

  const canAddSpell = newSpell.name.trim().length > 0 && newSpell.level >= 1 && newSpellSlots >= 1;

  const addSpell = () => {
    if (!canAddSpell) return;
    setForm((prev) => ({
      ...withSlotTotal(prev, newSpellCircle, clampSlots(newSpellSlots, 1)),
      spells: [...(prev.spells ?? []), { ...newSpell, name: newSpell.name.trim() }],
    }));
    setNewSpell({ ...EMPTY_SPELL });
    setNewSpellSlots(1);
  };

  const addCantrip = () => {
    if (!newCantrip.name.trim()) return;
    setForm((prev) => ({
      ...prev,
      spells: [...(prev.spells ?? []), { ...newCantrip, name: newCantrip.name.trim(), level: 0 }],
    }));
    setNewCantrip({ ...EMPTY_SPELL });
  };

  const updateSpell = (index: number, spell: Spell) =>
    setForm((prev) => {
      const circle = String(spell.level);
      const withSlots = spell.level > 0 && totalSpellSlots(prev, circle) < 1 ? withSlotTotal(prev, circle, 1) : prev;
      return { ...withSlots, spells: (prev.spells ?? []).map((current, i) => (i === index ? spell : current)) };
    });

  const restoreSpell = async (index: number) => {
    const key = spells[index]?.catalogKey;
    if (!key) return;
    setRestoringSpell(index);
    setSpellError(null);
    try {
      updateSpell(index, spellFromCatalog(await spellCatalogService.detail(key)));
    } catch (e: unknown) {
      setSpellError(e instanceof Error ? e.message : 'Não foi possível restaurar a magia original.');
    } finally {
      setRestoringSpell(null);
    }
  };

  const removeSpell = (index: number) => {
    setEditingSpell(null);
    setForm((prev) => ({
      ...prev,
      spells: (prev.spells ?? []).filter((_, i) => i !== index),
    }));
  };

  const syncTableLinks = async (characterId: string) => {
    const changes = myTables.flatMap((table) => {
      if (!table.id) return [];
      const wanted = selectedTableIds.includes(table.id);
      const linked = linkedTableIds.includes(table.id);
      if (wanted === linked) return [];
      return [
        {
          name: table.name,
          request: wanted ? tableService.linkNpc(table.id, characterId) : tableService.unlinkNpc(table.id, characterId),
        },
      ];
    });
    const results = await Promise.allSettled(changes.map((change) => change.request));
    const failed = changes.filter((_, index) => results[index].status === 'rejected').map((change) => change.name);
    if (failed.length > 0) {
      notify(`A ficha foi salva, mas o vínculo não mudou em: ${failed.join(', ')}.`, 'danger');
    }
  };

  const findProblem = (sections: SheetSection[]): { message: string; tab: SheetTab } | null => {
    if (sections.includes('personagem')) {
      if (!form.name.trim()) return { message: 'Dê um nome ao personagem antes de salvar.', tab: 'personagem' };
      if (classes.length === 0) return { message: 'Adicione ao menos uma classe à ficha.', tab: 'personagem' };
      if (classes.some((entry) => !entry.classe.trim())) {
        return { message: 'Preencha o nome de todas as classes ou remova as linhas vazias.', tab: 'personagem' };
      }
      if (!form.raca?.trim() || !form.alinhamento?.trim()) {
        return { message: 'Preencha a raça e o alinhamento antes de salvar.', tab: 'personagem' };
      }
    }
    if (sections.includes('atributos') && (form.deslocamento == null || !Number.isInteger(form.deslocamento))) {
      return { message: 'Informe o deslocamento em metros, só com números inteiros.', tab: 'atributos' };
    }
    return null;
  };

  const saveSections = async (characterId: string): Promise<Character> => {
    let current = form;
    for (const section of dirtySections) {
      const saved = normalizeSheet(await characterService.saveSection(characterId, section, sheetSection(current, section)));
      current = { ...current, ...saved };
      setForm((state) => ({ ...state, ...saved }));
      setBaseline((state) => ({ ...state, ...saved }));
    }
    return current;
  };

  const save = async () => {
    const problem = findProblem(id ? dirtySections : SHEET_SECTIONS);
    if (problem) {
      setSaveError(problem.message);
      setTab(problem.tab);
      return;
    }
    setSaving(true);
    setSaveError(null);
    const levelBefore: LoadLevel = id ? loadLevel(carriedLoad(baseline)) : 'NORMAL';
    try {
      const saved = id ? await saveSections(id) : await characterService.create({ ...form, rolagensDeAtributos: attributeRolls });
      const loadAfter = carriedLoad(saved);
      if (loadLevel(loadAfter) !== levelBefore) {
        notify(loadChangeMessage(saved.name, loadAfter), loadLevel(loadAfter) === 'NORMAL' ? 'success' : 'info');
      }
      const savedId = id ?? saved.id;
      if (!id && pendingPhoto && savedId) {
        try {
          await characterService.savePhoto(String(savedId), pendingPhoto);
        } catch (e: unknown) {
          notify(`A ficha foi salva, mas a foto não: ${e instanceof Error ? e.message : 'tente de novo editando a ficha.'}`, 'danger');
        }
      }
      if (showTableLinks && savedId) await syncTableLinks(String(savedId));
      onSaved(saved);
    } catch (e: unknown) {
      setSaveError(e instanceof Error ? e.message : 'Erro ao salvar a ficha.');
      setSaving(false);
    }
  };

  const tabs = SHEET_TABS.filter((entry) => entry !== 'rolagens' || Boolean(id)).map((entry) => ({
    id: entry,
    label: SHEET_TAB_LABEL[entry],
  }));

  const renderPersonagem = () => (
    <>
      <div className="row">
        <div className="field grow">
          <label htmlFor="name" className="required-mark">Nome</label>
          <input
            id="name"
            type="text"
            required
            value={form.name}
            onChange={(e) => setField('name', e.target.value)}
            placeholder="ex: Arannis, o Feiticeiro"
          />
        </div>
        <Select
          label="Tipo"
          required
          value={form.kind}
          onChange={(kind) => setField('kind', kind)}
          disabled={kindOptions.length === 1}
          options={kindOptions.map((kind) => ({
            value: kind,
            label: KIND_LABEL[kind],
            disabled: !allowedKinds.includes(kind),
          }))}
        />
      </div>

      <div className="row">
        <div className="field grow">
          <label htmlFor="raca" className="required-mark">Raça</label>
          <input
            id="raca"
            type="text"
            required
            maxLength={MAX_RACE_LENGTH}
            value={form.raca ?? ''}
            onChange={(e) => setField('raca', e.target.value)}
            placeholder="ex: Elfo"
          />
        </div>
        <div className="field grow">
          <label htmlFor="alinhamento" className="required-mark">Alinhamento</label>
          <input
            id="alinhamento"
            type="text"
            required
            maxLength={MAX_ALIGNMENT_LENGTH}
            value={form.alinhamento ?? ''}
            onChange={(e) => setField('alinhamento', e.target.value)}
            placeholder="ex: Neutro e Bom"
          />
        </div>
      </div>

      <div className="section-header">
        <h3 className="section-title">Classes</h3>
        <output className="computed-value" aria-live="polite" title="Soma dos níveis das classes">
          Nível {hasClasses ? totalClassLevel(classes) : form.level}
        </output>
      </div>
      {classes.map((entry, i) => (
        <div className="row row--aligned class-row" key={i}>
          <div className="field grow">
            <label htmlFor={`classe-${i}`} className="required-mark">Classe</label>
            <input
              id={`classe-${i}`}
              type="text"
              required
              maxLength={MAX_CLASS_LENGTH}
              value={entry.classe}
              onChange={(e) => changeClass(i, { classe: e.target.value })}
              placeholder="ex: Guerreiro"
            />
          </div>
          <div className="field grow">
            <label htmlFor={`subclasse-${i}`}>Subclasse</label>
            <input
              id={`subclasse-${i}`}
              type="text"
              maxLength={MAX_CLASS_LENGTH}
              value={entry.subclasse}
              onChange={(e) => changeClass(i, { subclasse: e.target.value })}
              placeholder="ex: Campeão"
            />
          </div>
          <div className="field">
            <label htmlFor={`nivel-${i}`} className="required-mark">Nível</label>
            <NumberInput
              id={`nivel-${i}`}
              required
              min={1}
              max={MAX_CLASS_LEVEL}
              value={entry.nivel}
              onChange={(nivel) => changeClassLevel(i, clampClassLevel(nivel))}
            />
          </div>
          <div className="field">
            <Select<string>
              label="Dado de vida"
              compact
              required
              value={String(entry.dadoVida ?? DEFAULT_HIT_DIE)}
              onChange={(die) => changeClass(i, { dadoVida: Number(die) })}
              options={HIT_DICE.map((die) => ({ value: String(die), label: `d${die}` }))}
            />
          </div>
          <div className="field">
            <label htmlFor={`dados-vida-${i}`} title="Dados de vida que ainda podem ser gastos para recuperar vida">
              Dados disponíveis
            </label>
            <NumberInput
              id={`dados-vida-${i}`}
              required
              min={0}
              max={entry.nivel}
              value={entry.dadosVidaDisponiveis ?? entry.nivel}
              onChange={(available) =>
                changeClass(i, { dadosVidaDisponiveis: Math.min(entry.nivel, Math.max(0, Math.trunc(available))) })
              }
            />
          </div>
          <button
            type="button"
            className="btn-remove"
            onClick={() => removeClass(i)}
            disabled={classes.length === 1}
            aria-label={`Remover classe ${entry.classe || i + 1}`}
          >
            ✕
          </button>
        </div>
      ))}
      <button type="button" className="btn btn-ghost add-class" onClick={addClass} disabled={classes.length >= MAX_CLASSES}>
        + Adicionar classe
      </button>

      <h3 className="section-title">Antecedente e personalidade</h3>
      <div className="field">
        <label htmlFor="antecedente">Antecedente</label>
        <input
          id="antecedente"
          type="text"
          maxLength={MAX_BACKGROUND_LENGTH}
          value={form.antecedente ?? ''}
          onChange={(e) => setField('antecedente', e.target.value)}
          placeholder="ex: Acólito, Criminoso, Soldado"
        />
      </div>
      <div className="personality-grid">
        {PERSONALITY_FIELDS.map(({ key, label, placeholder }) => (
          <div key={key} className="field">
            <label htmlFor={key}>{label}</label>
            <textarea
              id={key}
              rows={3}
              maxLength={MAX_PERSONALITY_LENGTH}
              value={form[key] ?? ''}
              onChange={(e) => setField(key, e.target.value)}
              placeholder={placeholder}
            />
            <span className="muted">
              {(form[key] ?? '').length}/{MAX_PERSONALITY_LENGTH}
            </span>
          </div>
        ))}
      </div>

      <h3 className="section-title">História</h3>
      <div className="field">
        <label htmlFor="backstory">História / descrição</label>
        <textarea
          id="backstory"
          rows={4}
          value={form.backstory ?? ''}
          onChange={(e) => setField('backstory', e.target.value)}
          placeholder="Quem é esse personagem?"
        />
      </div>

      {isNpcOrMonster && (
        <div className="field">
          <label htmlFor="personalityPrompt">Personalidade para a IA</label>
          <textarea
            id="personalityPrompt"
            rows={3}
            value={form.personalityPrompt ?? ''}
            onChange={(e) => setField('personalityPrompt', e.target.value)}
            placeholder="ex: Fale como um anão rabugento, desconfiado de forasteiros, que só ajuda por moedas de ouro."
          />
        </div>
      )}

      {showTableLinks && (
        <CheckList
          legend="Vincular às mesas (opcional)"
          hint="Nas mesas marcadas, a ficha aparece na aba Fichas e fica disponível para o combate."
          items={myTables.flatMap((table) =>
            table.id ? [{ id: table.id, label: table.name, detail: TABLE_STATUS_LABEL[table.status] }] : [],
          )}
          selected={selectedTableIds}
          emptyText="Você ainda não tem mesas abertas. Dá para vincular depois, ao criar a mesa ou dentro dela."
          loading={tablesLoading}
          error={tablesError}
          onChange={setSelectedTableIds}
        />
      )}
    </>
  );

  const renderAtributos = () => (
    <>
      <h3 className="section-title">Vida e defesa</h3>
      <div className="row row--aligned">
        <div className="field">
          <label htmlFor="hpMax" className="required-mark">HP máximo</label>
          <NumberInput id="hpMax" required min={1} value={form.hpMax} onChange={(hpMax) => setField('hpMax', hpMax)} />
        </div>
        <div className="field">
          <label htmlFor="hpCurrent" className="required-mark">HP atual</label>
          <NumberInput
            id="hpCurrent"
            required
            min={0}
            value={form.hpCurrent}
            onChange={(hpCurrent) => setField('hpCurrent', hpCurrent)}
          />
        </div>
        <div className="field">
          <label htmlFor="vidaTemporaria">Vida temporária</label>
          <NumberInput
            id="vidaTemporaria"
            min={0}
            value={form.vidaTemporaria}
            onChange={(vida) => setField('vidaTemporaria', vida)}
            onClear={() => setField('vidaTemporaria', undefined)}
          />
        </div>
        <div className="field">
          <label htmlFor="armorClass" className="required-mark">Classe de Armadura</label>
          <NumberInput
            id="armorClass"
            required
            min={0}
            value={form.armorClass}
            onChange={(armorClass) => setField('armorClass', armorClass)}
          />
        </div>
        <div className="field">
          <label htmlFor="caAdicional" title="Bônus de magias e equipamentos, como Escudo da Fé">
            CA adicional
          </label>
          <NumberInput
            id="caAdicional"
            min={0}
            max={MAX_EXTRA_ARMOR_CLASS}
            step={1}
            value={form.caAdicional ?? 0}
            onChange={(value) =>
              setField('caAdicional', Math.min(MAX_EXTRA_ARMOR_CLASS, Math.max(0, Math.trunc(value) || 0)))
            }
          />
        </div>
        <div className="field">
          <label htmlFor="bonusIniciativa" title="Somado à rolagem de iniciativa, para talentos como Alerta">
            Bônus de iniciativa
          </label>
          <NumberInput
            id="bonusIniciativa"
            min={MIN_INITIATIVE_BONUS}
            max={MAX_INITIATIVE_BONUS}
            step={1}
            value={form.bonusIniciativa ?? 0}
            onChange={(value) =>
              setField(
                'bonusIniciativa',
                Math.min(MAX_INITIATIVE_BONUS, Math.max(MIN_INITIATIVE_BONUS, Math.trunc(value) || 0)),
              )
            }
          />
        </div>
        <div className="field">
          <label htmlFor="deslocamento" className="required-mark">Deslocamento (metros)</label>
          <NumberInput
            id="deslocamento"
            required
            min={0}
            max={MAX_MOVEMENT}
            step={1}
            placeholder="ex: 9"
            value={form.deslocamento}
            onChange={(deslocamento) => setField('deslocamento', deslocamento)}
            onClear={() => setField('deslocamento', undefined)}
          />
        </div>
        <div className="field">
          <label htmlFor="passivePerception" title="10 + modificador de Sabedoria + bônus da perícia Percepção, se tiver proficiência">
            Percepção passiva
          </label>
          <output id="passivePerception" className="computed-value" aria-live="polite">
            {passivePerception(form)}
          </output>
        </div>
      </div>

      <AdditionalMovementsEditor
        movements={form.deslocamentosAdicionais ?? []}
        onChange={(movements) => setField('deslocamentosAdicionais', movements)}
      />

      <div className="death-saves">
        <label className={`inspiration-toggle ${form.inspiracao ? 'active' : ''}`}>
          <input
            type="checkbox"
            checked={Boolean(form.inspiracao)}
            onChange={(e) => setField('inspiracao', e.target.checked)}
          />
          Inspiração
        </label>
        {(
          [
            ['sucessosContraMorte', 'Sucessos', 'success'],
            ['falhasContraMorte', 'Falhas', 'failure'],
          ] as const
        ).map(([key, label, tone]) => (
          <fieldset key={key} className={`death-save-group death-save-group--${tone}`}>
            <legend>{label} contra a morte</legend>
            {Array.from({ length: DEATH_SAVE_MARKS }, (_, mark) => (
              <input
                key={mark}
                type="checkbox"
                aria-label={`${label} contra a morte: ${mark + 1} de ${DEATH_SAVE_MARKS}`}
                checked={mark < (form[key] ?? 0)}
                onChange={(e) => setDeathSaves(key, mark, e.target.checked)}
              />
            ))}
          </fieldset>
        ))}
        <button
          type="button"
          className="btn btn-ghost death-saves-clear"
          onClick={clearDeathSaves}
          disabled={!form.sucessosContraMorte && !form.falhasContraMorte}
        >
          Limpar testes
        </button>
      </div>

      <div className="section-header">
        <h3 className="section-title">Atributos</h3>
        {!id && (
          <button
            type="button"
            className="btn btn-roll"
            onClick={rollAllAttributes}
            disabled={attributeRollsLeft <= 0}
            title="Rola 4d6 descartando o menor para cada atributo"
          >
            🎲 Rolar todos ({attributeRollsLeft}/{MAX_ATTRIBUTE_ROLLS})
          </button>
        )}
      </div>
      {id && <p className="muted-hint">Os dados de atributo só podem ser rolados na criação da ficha.</p>}
      {!id && (
        <p className="muted-hint" aria-live="polite">
          {attributeRollsLeft > 0
            ? `Você tem ${attributeRollsLeft} de ${MAX_ATTRIBUTE_ROLLS} rolagens para esta ficha. Cada uma rola os seis atributos e fica no histórico da ficha.`
            : 'Você usou as 3 rolagens desta ficha. Fique com os valores rolados ou edite os atributos manualmente.'}
        </p>
      )}
      <div className="field proficiency-default">
        <label htmlFor="proficiencyBonus" className="required-mark" title="Valor sugerido ao marcar um atributo ou perícia">
          Bônus de proficiência
        </label>
        <NumberInput
          id="proficiencyBonus"
          required
          min={0}
          max={10}
          value={form.proficiencyBonus ?? DEFAULT_PROFICIENCY_BONUS}
          onChange={(bonus) => setField('proficiencyBonus', bonus)}
        />
      </div>

      <div className="attrs-grid">
        {ATTRIBUTE_KEYS.map((key) => (
          <div className="field attr-field" key={key}>
            <label htmlFor={key} className="required-mark">{ATTRIBUTE_LABEL[key]}</label>
            <div className="attr-input-row">
              <NumberInput
                id={key}
                required
                min={8}
                max={20}
                value={form.attributes[key]}
                onChange={(score) => setAttribute(key, score)}
              />
            </div>
            <span className="modifier">{modifierFor(key)}</span>
            <label className={`saving-throw ${form.savingThrows?.[key] !== undefined ? 'proficient' : ''}`}>
              <input
                type="checkbox"
                checked={form.savingThrows?.[key] !== undefined}
                onChange={() => toggleSavingThrow(key)}
              />
              Proficiente ({formatModifier(attributeRollModifier(form, key))})
            </label>
            {form.savingThrows?.[key] !== undefined && (
              <div className="bonus-input">
                <label htmlFor={`bonus-${key}`} className="required-mark">Bônus</label>
                <NumberInput
                  id={`bonus-${key}`}
                  required
                  min={0}
                  max={MAX_PROFICIENCY_BONUS}
                  value={form.savingThrows[key]}
                  onChange={(bonus) => setSavingThrowBonus(key, bonus)}
                />
              </div>
            )}
          </div>
        ))}
      </div>

      <h3 className="section-title">Perícias</h3>
      <p className="muted-hint">
        Cada perícia usa o modificador do seu atributo. Marque as perícias com proficiência e ajuste o bônus de cada uma
        (por exemplo, dobrado para especialização). A proficiência no atributo não passa para as perícias.
      </p>
      <div className="skills-grid">
        {ALL_SKILLS.map((skill) => {
          const bonus = form.skills?.[skill];
          const active = bonus !== undefined;
          return (
            <div key={skill} className={`skill-row ${active ? 'proficient' : ''}`}>
              <input id={`skill-${skill}`} type="checkbox" checked={active} onChange={() => toggleSkill(skill)} />
              <span className="skill-mod">{skillModifier(skill)}</span>
              <label htmlFor={`skill-${skill}`} className="skill-name">{SKILL_LABEL[skill]}</label>
              <span className="skill-attr">({ATTRIBUTE_LABEL[SKILL_ATTRIBUTE[skill]].slice(0, 3)})</span>
              {active && (
                <NumberInput
                  className="skill-bonus"
                  required
                  min={0}
                  max={MAX_PROFICIENCY_BONUS}
                  value={bonus}
                  onChange={(value) => setSkillBonus(skill, value)}
                  aria-label={`Bônus de ${SKILL_LABEL[skill]}`}
                />
              )}
            </div>
          );
        })}
      </div>
    </>
  );

  const renderHabilidades = () => (
    <>
      <AbilityListEditor
        id="habilidades"
        title="Habilidades de classe e subclasse"
        addLabel="Adicionar habilidade"
        values={form.habilidades ?? []}
        onChange={(values) => setField('habilidades', values)}
        emptyText="Nenhuma habilidade de classe ou subclasse na ficha."
        namePlaceholder="ex: Ataque Furtivo"
        descriptionPlaceholder="Nível, efeito, alcance e usos por descanso."
      />

      <AbilityListEditor
        id="habilidadesRaca"
        title="Habilidades de raça"
        addLabel="Adicionar habilidade de raça"
        values={form.habilidadesRaca ?? []}
        onChange={(values) => setField('habilidadesRaca', values)}
        emptyText="Nenhuma habilidade de raça na ficha."
        namePlaceholder="ex: Visão no Escuro"
        descriptionPlaceholder="Efeito e usos da habilidade."
      />

      <AbilityListEditor
        id="talentos"
        title="Talentos"
        addLabel="Adicionar talento"
        values={form.talentos ?? []}
        onChange={(values) => setField('talentos', values)}
        emptyText="Nenhum talento na ficha."
        namePlaceholder="ex: Alerta"
        descriptionPlaceholder="Efeito e usos do talento."
      />

      <h3 className="section-title">Idiomas e proficiências</h3>
      <div className="proficiency-lists">
        {PROFICIENCY_LISTS.map(({ key, label, placeholder, empty }) => (
          <TextListEditor
            key={key}
            id={`new-${key}`}
            label={label}
            values={form[key] ?? []}
            onChange={(values) => setField(key, values)}
            max={MAX_PROFICIENCY_ENTRIES}
            maxLength={MAX_PROFICIENCY_ENTRY_LENGTH}
            placeholder={placeholder}
            emptyText={empty}
            suggestions={key === 'idiomas' ? STANDARD_LANGUAGES : undefined}
          />
        ))}
      </div>
    </>
  );

  const renderEquipamento = () => (
    <>
      <h3 className="section-title">Moedas</h3>
      <div className="row coins-row">
        {COINS.map(({ field, label, short }) => (
          <div key={field} className="field">
            <label htmlFor={field}>
              {label} ({short})
            </label>
            <NumberInput
              id={field}
              required
              min={0}
              max={MAX_COINS}
              step={1}
              value={form[field] ?? 0}
              onChange={(value) => setField(field, Math.min(MAX_COINS, Math.max(0, Math.trunc(value) || 0)))}
            />
          </div>
        ))}
      </div>

      <h3 className="section-title">Armas e armaduras</h3>
      {equipamentos.length > 0 ? (
        <ul className="items-list">
          {equipamentos.map((equipment, i) => {
            const details = equipmentDetails(equipment);
            return (
              <li key={`${equipment.nome}-${i}`} className="item-row equipment-row">
                <span className="equipment-summary">
                  <span className={`equipment-type equipment-type--${equipment.tipo.toLowerCase()}`}>
                    {EQUIPMENT_TYPE_LABEL[equipment.tipo]}
                  </span>
                  <strong>{equipment.nome}</strong>
                  {equipment.catalogKey && (
                    <span className={`spell-origin ${equipment.editada ? 'spell-origin--edited' : ''}`}>
                      {equipment.editada ? 'Editada' : 'SRD 5.2'}
                    </span>
                  )}
                  {details.length > 0 && <span className="equipment-details">{details.join(' · ')}</span>}
                </span>
                {equipment.catalogKey && equipment.editada && (
                  <button
                    type="button"
                    className="btn btn-ghost spell-action"
                    onClick={() => void restoreEquipment(i)}
                    disabled={restoringEquipment === i}
                  >
                    {restoringEquipment === i ? 'Restaurando…' : 'Restaurar original'}
                  </button>
                )}
                <button
                  type="button"
                  className="btn-remove"
                  onClick={() => removeEquipment(i)}
                  aria-label={`Remover ${equipment.nome}`}
                >
                  ✕
                </button>
              </li>
            );
          })}
        </ul>
      ) : (
        <p className="muted-hint">Nenhuma arma ou armadura na ficha.</p>
      )}
      {equipmentError && <p className="text-list-warning">{equipmentError}</p>}

      <div className="add-spell card-inner add-equipment">
        <h4>
          Adicionar arma ou armadura ({equipamentos.length}/{MAX_EQUIPMENT})
        </h4>
        <div className="choice-toggle" role="radiogroup" aria-label="Tipo do equipamento">
          {EQUIPMENT_TYPES.map((type) => (
            <button
              key={type}
              type="button"
              role="radio"
              aria-checked={newEquipment.tipo === type}
              className={`btn btn-ghost choice-toggle-option ${newEquipment.tipo === type ? 'choice-toggle-option--active' : ''}`}
              onClick={() => changeNewEquipmentType(type)}
            >
              {EQUIPMENT_TYPE_LABEL[type]}
            </button>
          ))}
        </div>
        <EquipmentNameField
          id="equipment-name"
          category={newEquipment.tipo}
          emptyMessage={`Nenhuma ${newEquipmentIsWeapon ? 'arma' : 'armadura'} do catálogo com esse nome. Você pode cadastrar uma personalizada.`}
          value={newEquipment.nome}
          maxLength={MAX_EQUIPMENT_NAME_LENGTH}
          placeholder={newEquipmentIsWeapon ? 'ex: Espada longa' : 'ex: Cota de malha'}
          disabled={equipamentos.length >= MAX_EQUIPMENT}
          onChange={(nome) => changeNewEquipment({ nome })}
          onChoose={chooseCatalogEquipment}
          onSubmit={addEquipment}
        />
        {newEquipment.catalogKey && (
          <p className="muted-hint">
            Preenchido pelo SRD 5.2.{newEquipment.editada ? ' Você alterou algum campo, então vai aparecer como editada.' : ''}
          </p>
        )}
        {newEquipmentIsWeapon ? (
          <div className="row">
            <div className="field">
              <label htmlFor="equipment-damage">Dado de dano</label>
              <input
                id="equipment-damage"
                type="text"
                maxLength={6}
                value={newEquipment.dano ?? ''}
                onChange={(e) => changeNewEquipment({ dano: e.target.value })}
                onKeyDown={addEquipmentOnEnter}
                aria-invalid={newEquipmentDamageInvalid}
                aria-describedby={newEquipmentDamageInvalid ? 'equipment-damage-error' : undefined}
                placeholder="ex: 1d8"
              />
            </div>
            <div className="field">
              <label htmlFor="equipment-damage-type">Tipo de dano</label>
              <input
                id="equipment-damage-type"
                type="text"
                maxLength={MAX_EQUIPMENT_DAMAGE_TYPE_LENGTH}
                value={newEquipment.tipoDano ?? ''}
                onChange={(e) => changeNewEquipment({ tipoDano: e.target.value })}
                onKeyDown={addEquipmentOnEnter}
                placeholder="ex: Cortante"
              />
            </div>
            <Select
              label="Atributo base"
              value={newEquipment.atributo ?? ''}
              onChange={(atributo) =>
                setNewEquipment((current) => ({ ...current, atributo: atributo === '' ? null : atributo }))
              }
              options={[
                { value: '', label: 'Nenhum' },
                ...ATTRIBUTE_KEYS.map((key) => ({ value: key, label: ATTRIBUTE_LABEL[key] })),
              ]}
            />
            <Select<WeaponMastery | ''>
              label="Maestria"
              value={newEquipment.maestria ?? ''}
              onChange={(maestria) => changeNewEquipment({ maestria: maestria === '' ? null : maestria })}
              options={[
                { value: '', label: 'Nenhuma' },
                ...WEAPON_MASTERIES.map((mastery) => ({ value: mastery, label: mastery })),
              ]}
            />
          </div>
        ) : (
          <div className="field">
            <label htmlFor="equipment-armor-class">CA</label>
            <NumberInput
              id="equipment-armor-class"
              min={0}
              max={MAX_EQUIPMENT_ARMOR_CLASS}
              value={newEquipment.classeArmadura ?? undefined}
              onChange={(classeArmadura) => changeNewEquipment({ classeArmadura })}
              onClear={() => changeNewEquipment({ classeArmadura: null })}
              onKeyDown={addEquipmentOnEnter}
            />
          </div>
        )}
        <div className="field">
          <label htmlFor="equipment-properties">Propriedades</label>
          <input
            id="equipment-properties"
            type="text"
            maxLength={MAX_EQUIPMENT_PROPERTIES_LENGTH}
            value={newEquipment.propriedades ?? ''}
            onChange={(e) => changeNewEquipment({ propriedades: e.target.value })}
            onKeyDown={addEquipmentOnEnter}
            placeholder={newEquipmentIsWeapon ? 'ex: Versátil, acuidade' : 'ex: Pesada, desvantagem em Furtividade'}
          />
        </div>
        <div className="field">
          <label htmlFor="equipment-weight">Peso (kg)</label>
          <NumberInput
            id="equipment-weight"
            min={0}
            max={MAX_EQUIPMENT_WEIGHT_KG}
            step={0.5}
            inputMode="decimal"
            value={newEquipment.pesoKg ?? undefined}
            onChange={(pesoKg) => changeNewEquipment({ pesoKg })}
            onClear={() => changeNewEquipment({ pesoKg: null })}
            onKeyDown={addEquipmentOnEnter}
            aria-invalid={newEquipmentWeightInvalid}
            aria-describedby={newEquipmentWeightInvalid ? 'equipment-weight-error' : undefined}
          />
        </div>
        {newEquipmentWeightInvalid && (
          <p id="equipment-weight-error" className="form-error">
            O peso deve ficar entre 0 e {MAX_EQUIPMENT_WEIGHT_KG} kg.
          </p>
        )}
        {newEquipmentDamageInvalid && (
          <p id="equipment-damage-error" className="form-error">
            Use um dado como 1d8 ou 2d6.
          </p>
        )}
        <button type="button" className="btn btn-ghost" onClick={addEquipment} disabled={!canAddEquipment}>
          + Adicionar {newEquipmentIsWeapon ? 'arma' : 'armadura'}
        </button>
      </div>

      <EquipmentPackPicker
        characterId={id}
        appliedPack={form.pacoteEquipamento}
        pendingPack={id ? null : form.pacoteEquipamento}
        dirty={dirtySections.includes('equipamento')}
        onPendingChange={(pack) => setField('pacoteEquipamento', pack)}
        onApplied={applyPackResult}
      />

      <h3 className="section-title">Itens</h3>
      {items.length > 0 ? (
        <ul className="items-list">
          {items.map((item, i) => {
            const totalWeight = itemTotalWeight(item);
            return (
              <li key={`${item.nome}-${i}`} className="item-row sheet-item-row">
                <span className="equipment-summary">
                  <strong>{item.nome}</strong>
                  {item.catalogKey && (
                    <span className={`spell-origin ${item.editado ? 'spell-origin--edited' : ''}`}>
                      {item.editado ? 'Editado' : 'SRD 5.2'}
                    </span>
                  )}
                  {fromPack(item) && <span className="item-from-pack">do pacote</span>}
                  {totalWeight !== null && (
                    <span className="equipment-details">
                      {item.quantidade > 1
                        ? `${formatWeight(totalWeight)} (${formatWeight(item.pesoKg ?? 0)} cada)`
                        : formatWeight(totalWeight)}
                    </span>
                  )}
                </span>
                <div className="sheet-item-quantity">
                  <NumberInput
                    id={`item-quantity-${i}`}
                    aria-label={`Quantidade de ${item.nome}`}
                    min={1}
                    max={MAX_ITEM_QUANTITY}
                    value={item.quantidade}
                    onChange={(quantidade) => changeItemQuantity(i, quantidade)}
                  />
                </div>
                {item.catalogKey && item.editado && (
                  <button
                    type="button"
                    className="btn btn-ghost spell-action"
                    onClick={() => void restoreItem(i)}
                    disabled={restoringItem === i}
                  >
                    {restoringItem === i ? 'Restaurando…' : 'Restaurar original'}
                  </button>
                )}
                <button
                  type="button"
                  className="btn-remove"
                  onClick={() => removeItem(i)}
                  aria-label={`Remover ${item.nome}`}
                >
                  ✕
                </button>
              </li>
            );
          })}
        </ul>
      ) : (
        <p className="muted-hint">Nenhum item na ficha.</p>
      )}
      {itemError && <p className="text-list-warning">{itemError}</p>}

      <div className="add-spell card-inner add-equipment">
        <h4>
          Adicionar item ({items.length}/{MAX_ITEMS})
        </h4>
        <EquipmentNameField
          id="new-item"
          value={newItem.nome}
          maxLength={MAX_ITEM_LENGTH}
          placeholder="ex: Corda de cânhamo"
          disabled={items.length >= MAX_ITEMS}
          emptyMessage="Nenhum item do catálogo com esse nome. Você pode cadastrar um personalizado."
          onChange={(nome) => changeNewItem({ nome })}
          onChoose={chooseCatalogItem}
          onSubmit={addItem}
        />
        {newItem.catalogKey && (
          <p className="muted-hint">
            Preenchido pelo SRD 5.2.{newItem.editado ? ' Você alterou o nome ou o peso, então vai aparecer como editado.' : ''}
          </p>
        )}
        <div className="row">
          <div className="field">
            <label htmlFor="new-item-quantity">Quantidade</label>
            <NumberInput
              id="new-item-quantity"
              min={1}
              max={MAX_ITEM_QUANTITY}
              value={newItem.quantidade}
              onChange={(quantidade) => setNewItem((current) => ({ ...current, quantidade }))}
              onKeyDown={addItemOnEnter}
              aria-invalid={newItemQuantityInvalid}
              aria-describedby={newItemQuantityInvalid ? 'new-item-quantity-error' : undefined}
              disabled={items.length >= MAX_ITEMS}
            />
          </div>
          <div className="field">
            <label htmlFor="new-item-weight">Peso por unidade (kg)</label>
            <NumberInput
              id="new-item-weight"
              min={0}
              max={MAX_EQUIPMENT_WEIGHT_KG}
              step={0.5}
              inputMode="decimal"
              value={newItem.pesoKg ?? undefined}
              onChange={(pesoKg) => changeNewItem({ pesoKg })}
              onClear={() => changeNewItem({ pesoKg: null })}
              onKeyDown={addItemOnEnter}
              aria-invalid={newItemWeightInvalid}
              aria-describedby={newItemWeightInvalid ? 'new-item-weight-error' : undefined}
              disabled={items.length >= MAX_ITEMS}
            />
          </div>
        </div>
        {newItemQuantityInvalid && (
          <p id="new-item-quantity-error" className="form-error">
            A quantidade deve ficar entre 1 e {MAX_ITEM_QUANTITY}.
          </p>
        )}
        {newItemWeightInvalid && (
          <p id="new-item-weight-error" className="form-error">
            O peso deve ficar entre 0 e {MAX_EQUIPMENT_WEIGHT_KG} kg.
          </p>
        )}
        <button type="button" className="btn btn-ghost" onClick={addItem} disabled={!canAddItem}>
          + Adicionar item
        </button>
      </div>
    </>
  );

  const renderSpellCard = (spell: Spell, index: number) =>
    editingSpell === index ? (
      <div key={index} className="spell-card spell-card--editing">
        <SpellEditor
          id={`spell-edit-${index}`}
          spell={spell}
          onChange={(changed) => updateSpell(index, changed)}
          cantrip={spell.level === 0}
          sheetClasses={sheetClasses}
          takenCatalogKeys={catalogKeysExcept(index)}
          namePlaceholder="Nome"
        />
        <button
          type="button"
          className="btn btn-ghost"
          onClick={() => setEditingSpell(null)}
          disabled={!spell.name.trim()}
        >
          Concluir edição
        </button>
      </div>
    ) : (
      <div key={index} className="spell-card">
        <div className="spell-card-header">
          <span className="spell-name">{spell.name}</span>
          <span className="spell-level">{spell.level === 0 ? 'Truque' : `${spell.level}º círculo`}</span>
          {spell.catalogKey && (
            <span className={`spell-origin ${spell.editada ? 'spell-origin--edited' : ''}`}>
              {spell.editada ? 'Editada' : spell.versaoRegras ?? 'SRD'}
            </span>
          )}
          <button type="button" className="btn btn-ghost spell-action" onClick={() => setEditingSpell(index)}>
            Editar
          </button>
          {spell.catalogKey && (spell.editada || spell.desatualizada) && (
            <button
              type="button"
              className="btn btn-ghost spell-action"
              onClick={() => void restoreSpell(index)}
              disabled={restoringSpell === index}
            >
              {restoringSpell === index
                ? spell.desatualizada
                  ? 'Atualizando…'
                  : 'Restaurando…'
                : spell.desatualizada
                  ? 'Atualizar para 2024'
                  : 'Restaurar original'}
            </button>
          )}
          <button
            type="button"
            className="btn-remove"
            onClick={() => removeSpell(index)}
            aria-label={`Remover ${spell.name}`}
          >
            ✕
          </button>
        </div>
        <SpellDetails spell={spell} />
      </div>
    );

  const renderMagias = () => (
    <>
      <p className="muted-hint spell-attribution">
        Ao digitar o nome, o app sugere magias e truques do{' '}
        <a href="https://dnd.wizards.com/resources/systems-reference-document" target="_blank" rel="noreferrer">
          SRD 5.1
        </a>
        , da Wizards of the Coast LLC, licenciado sob a{' '}
        <a href="https://creativecommons.org/licenses/by/4.0/legalcode" target="_blank" rel="noreferrer">
          CC-BY-4.0
        </a>
        . Os textos estão em inglês, com ajustes de formatação, e todos os campos podem ser editados na ficha.
      </p>
      {spellError && <p className="text-list-warning">{spellError}</p>}

      <h3 className="section-title">Truques</h3>
      <p className="muted-hint">Truques não têm círculo nem gastam espaços de magia: podem ser usados à vontade.</p>

      {cantrips.length > 0 && (
        <div className="spells-list">{cantrips.map(({ spell, index }) => renderSpellCard(spell, index))}</div>
      )}

      <div className="add-spell card-inner">
        <h4>Adicionar truque</h4>
        <SpellEditor
          id="cantrip"
          spell={newCantrip}
          onChange={(spell) => setNewCantrip({ ...spell, level: 0 })}
          cantrip
          sheetClasses={sheetClasses}
          takenCatalogKeys={catalogKeysExcept(null)}
          namePlaceholder="ex: Fire Bolt"
        />
        <button type="button" className="btn btn-ghost" onClick={addCantrip} disabled={!newCantrip.name.trim()}>
          + Adicionar truque
        </button>
      </div>

      <h3 className="section-title">Magias e espaços de magia</h3>

      {circlesInUse.length > 0 && (
        <div className="slot-tracker">
          <div className="slot-tracker-head">
            <h4>Espaços de magia</h4>
            <button type="button" className="btn btn-ghost" onClick={restAllSlots}>
              Descansar: restaurar todos
            </button>
          </div>
          {circlesInUse.map((circle) => {
            const remaining = remainingSpellSlots(form, circle);
            const total = totalSpellSlots(form, circle);
            return (
              <div key={circle} className={`slot-row ${remaining === 0 ? 'slot-row--empty' : ''}`}>
                <span className="slot-circle">{circle}º círculo</span>
                <div className="slot-remaining" role="group" aria-label={`Espaços restantes do ${circle}º círculo`}>
                  <button
                    type="button"
                    className="slot-step"
                    onClick={() => setSlotRemaining(circle, remaining - 1)}
                    disabled={remaining <= 0}
                    aria-label={`Gastar um espaço do ${circle}º círculo`}
                  >
                    −
                  </button>
                  <strong aria-live="polite">
                    {remaining}/{total}
                  </strong>
                  <button
                    type="button"
                    className="slot-step"
                    onClick={() => setSlotRemaining(circle, remaining + 1)}
                    disabled={remaining >= total}
                    aria-label={`Recuperar um espaço do ${circle}º círculo`}
                  >
                    +
                  </button>
                </div>
                <label className="slot-total">
                  <span className="required-mark">Total</span>
                  <NumberInput
                    required
                    min={1}
                    max={MAX_SPELL_SLOTS}
                    value={total}
                    onChange={(value) => setSlotTotal(circle, value)}
                  />
                </label>
                {!circleHasSpells(circle) && (
                  <button
                    type="button"
                    className="btn-remove"
                    onClick={() => removeCircle(circle)}
                    aria-label={`Remover espaços do ${circle}º círculo`}
                  >
                    ✕
                  </button>
                )}
              </div>
            );
          })}
        </div>
      )}

      {spells.some((spell) => spell.level > 0) && (
        <div className="spells-list">
          {spells.map((spell, index) => (spell.level > 0 ? renderSpellCard(spell, index) : null))}
        </div>
      )}

      <div className="add-spell card-inner">
        <h4>Adicionar magia</h4>
        <SpellEditor
          id="spell"
          spell={newSpell}
          onChange={changeNewSpell}
          cantrip={false}
          sheetClasses={sheetClasses}
          takenCatalogKeys={catalogKeysExcept(null)}
          namePlaceholder="ex: Fireball"
        >
          <Select
            label="Círculo (obrigatório)"
            value={newSpellCircle}
            onChange={chooseSpellCircle}
            options={[{ value: '', label: 'Escolha o círculo' }, ...circleOptions]}
          />
          {newSpellCircle !== '' && (
            <div className="field">
              <label htmlFor="spell-slots">Espaços de magia do {newSpellCircle}º círculo</label>
              <NumberInput
                id="spell-slots"
                min={1}
                max={MAX_SPELL_SLOTS}
                value={newSpellSlots}
                onChange={setNewSpellSlots}
                onClear={() => setNewSpellSlots(0)}
              />
            </div>
          )}
        </SpellEditor>
        <button type="button" className="btn btn-ghost" onClick={addSpell} disabled={!canAddSpell}>
          + Adicionar magia
        </button>
      </div>
    </>
  );

  const renderRolagens = () => (
    <>
      <p className="muted-hint">
        As rolagens valem na hora, sem precisar salvar, e ficam no histórico da ficha. Se a ficha estiver numa mesa com
        sessão ativa, aparecem também no chat de rolagens.
      </p>
      <div className="sheet-rolls-grid">
        <HitPointRolls character={rollCharacter} onRolled={(rolled, roll) => applyRolledCharacter(rolled, roll.id)} />
        {!rollCharacter.moedasRoladas && !embedded ? (
          <CoinRolls character={rollCharacter} onRolled={(rolled, roll) => applyRolledCharacter(rolled, roll.id)} />
        ) : (
          <p className="muted-hint">
            {rollCharacter.moedasRoladas
              ? 'As moedas desta ficha já foram roladas. A partir de agora, acrescente moedas conforme a história.'
              : 'Durante a mesa não se rolam moedas. Acrescente as moedas conforme a história.'}
          </p>
        )}
      </div>
      <h3 className="section-title">Histórico</h3>
      <SheetRollHistory load={loadRollHistory} refreshKey={lastRollId ?? undefined} />
    </>
  );

  const appearance = form.aparencia ?? EMPTY_APPEARANCE;
  const setAppearance = (changes: Partial<Appearance>) =>
    setField('aparencia', { ...(form.aparencia ?? EMPTY_APPEARANCE), ...changes });
  const heightInvalid = appearance.alturaM !== null && !(appearance.alturaM > 0 && appearance.alturaM <= MAX_HEIGHT_M);
  const bodyWeightInvalid =
    appearance.pesoKg !== null && !(appearance.pesoKg > 0 && appearance.pesoKg <= MAX_CHARACTER_WEIGHT_KG);

  const renderAparencia = () => {
    const liveLoad = tabStatus.atributos === 'loaded' && tabStatus.equipamento === 'loaded';
    const load = liveLoad || !form.carga ? carriedLoad(form) : form.carga;
    const usage = load.capacidadeKg > 0 ? Math.min(100, (load.totalKg / load.capacidadeKg) * 100) : 100;
    const overPushLimit = load.totalKg > load.limiteParaEmpurrarKg;
    return (
      <>
        <h3 className="section-title">Foto (opcional)</h3>
        {id ? (
          <CharacterPhoto name={form.name} load={loadPhoto} onSave={savePhoto} onRemove={removePhoto} />
        ) : (
          <CharacterPhoto
            name={form.name}
            load={loadPendingPhoto}
            onSave={keepPendingPhoto}
            onRemove={discardPendingPhoto}
          />
        )}
        <h3 className="section-title">Descrição física</h3>
        <div className="row">
          <div className="field">
            <label htmlFor="appearance-age">Idade</label>
            <input
              id="appearance-age"
              type="text"
              maxLength={MAX_AGE_LENGTH}
              value={appearance.idade}
              onChange={(e) => setAppearance({ idade: e.target.value })}
              placeholder="ex: 27 anos"
            />
          </div>
          <div className="field">
            <label htmlFor="appearance-height">Altura (m)</label>
            <NumberInput
              id="appearance-height"
              min={0}
              max={MAX_HEIGHT_M}
              step={0.01}
              inputMode="decimal"
              placeholder="ex: 1,75"
              value={appearance.alturaM ?? undefined}
              onChange={(alturaM) => setAppearance({ alturaM })}
              onClear={() => setAppearance({ alturaM: null })}
              aria-invalid={heightInvalid}
              aria-describedby={heightInvalid ? 'appearance-height-error' : undefined}
            />
          </div>
          <div className="field">
            <label htmlFor="appearance-weight">Peso (kg)</label>
            <NumberInput
              id="appearance-weight"
              min={0}
              max={MAX_CHARACTER_WEIGHT_KG}
              step={0.5}
              inputMode="decimal"
              placeholder="ex: 70"
              value={appearance.pesoKg ?? undefined}
              onChange={(pesoKg) => setAppearance({ pesoKg })}
              onClear={() => setAppearance({ pesoKg: null })}
              aria-invalid={bodyWeightInvalid}
              aria-describedby={bodyWeightInvalid ? 'appearance-weight-error' : undefined}
            />
          </div>
        </div>
        {heightInvalid && (
          <p id="appearance-height-error" className="form-error">
            A altura deve ser maior que zero e no máximo {MAX_HEIGHT_M.toLocaleString('pt-BR')} m.
          </p>
        )}
        {bodyWeightInvalid && (
          <p id="appearance-weight-error" className="form-error">
            O peso deve ser maior que zero e no máximo {MAX_CHARACTER_WEIGHT_KG.toLocaleString('pt-BR')} kg.
          </p>
        )}
        <div className="row">
          {APPEARANCE_TRAITS.map(({ key, label, placeholder }) => (
            <div key={key} className="field">
              <label htmlFor={`appearance-${key}`}>{label}</label>
              <input
                id={`appearance-${key}`}
                type="text"
                maxLength={MAX_APPEARANCE_TRAIT_LENGTH}
                value={appearance[key]}
                onChange={(e) => setAppearance({ [key]: e.target.value })}
                placeholder={placeholder}
              />
            </div>
          ))}
        </div>
        <div className="field">
          <label htmlFor="appearance-description">Aparência</label>
          <textarea
            id="appearance-description"
            rows={4}
            maxLength={MAX_APPEARANCE_DESCRIPTION_LENGTH}
            value={appearance.descricao}
            onChange={(e) => setAppearance({ descricao: e.target.value })}
            placeholder="Marcas, cicatrizes, tatuagens, roupas, postura, voz..."
          />
          <span className="muted">
            {appearance.descricao.length}/{MAX_APPEARANCE_DESCRIPTION_LENGTH}
          </span>
        </div>

        <h3 className="section-title">Carga</h3>
        <ul className="load-summary">
          <li>
            <span>Armas e armaduras</span>
            <strong>{formatWeight(load.equipamentosKg)}</strong>
          </li>
          <li>
            <span>Itens</span>
            <strong>{formatWeight(load.itensKg)}</strong>
          </li>
          <li>
            <span>Moedas (50 moedas pesam 0,5 kg)</span>
            <strong>{formatWeight(load.moedasKg)}</strong>
          </li>
          <li className="load-summary-total">
            <span>Total carregado</span>
            <strong>{formatWeight(load.totalKg)}</strong>
          </li>
          <li>
            <span>Capacidade de carga (Força {form.attributes.forca} × 7,5 kg)</span>
            <strong>{formatWeight(load.capacidadeKg)}</strong>
          </li>
          {appearance.pesoKg !== null && !bodyWeightInvalid && (
            <li>
              <span>Personagem com tudo o que carrega</span>
              <strong>{formatWeight(Math.round((appearance.pesoKg + load.totalKg) * 100) / 100)}</strong>
            </li>
          )}
        </ul>
        <div
          className={`load-meter ${load.acimaDaCapacidade ? 'load-meter--over' : ''}`}
          role="meter"
          aria-label="Carga em relação à capacidade"
          aria-valuemin={0}
          aria-valuemax={load.capacidadeKg}
          aria-valuenow={load.totalKg}
        >
          <span style={{ width: `${usage}%` }} />
        </div>
        {load.acimaDaCapacidade ? (
          <p className="text-list-warning" role="status">
            {overPushLimit
              ? `A carga passou também do limite para empurrar, arrastar ou erguer (${formatWeight(load.limiteParaEmpurrarKg)}).`
              : `A carga passou da capacidade. Até ${formatWeight(load.limiteParaEmpurrarKg)} o personagem ainda consegue empurrar, arrastar ou erguer, mas com deslocamento de no máximo 1,5 m.`}
          </p>
        ) : (
          <p className="muted-hint">
            Dentro da capacidade. O personagem consegue empurrar, arrastar ou erguer até{' '}
            {formatWeight(load.limiteParaEmpurrarKg)}.
          </p>
        )}
        {load.semPeso > 0 && (
          <p className="muted-hint">
            {load.semPeso === 1
              ? '1 arma, armadura ou item está sem peso e não entra na conta.'
              : `${load.semPeso} armas, armaduras ou itens estão sem peso e não entram na conta.`}{' '}
            Informe o peso na aba Equipamento.
          </p>
        )}
      </>
    );
  };

  const renderTab = () => {    const status = tabStatus[tab];
    if (status === 'error') {
      return (
        <LoadError
          title={`Não foi possível abrir a aba ${SHEET_TAB_LABEL[tab]}`}
          message={tabErrors[tab] ?? 'Tente novamente.'}
          onRetry={() => loadTab(tab, true)}
        />
      );
    }
    if (status !== 'loaded') {
      return <p className="muted">Abrindo a aba {SHEET_TAB_LABEL[tab]}...</p>;
    }
    switch (tab) {
      case 'personagem':
        return renderPersonagem();
      case 'atributos':
        return renderAtributos();
      case 'habilidades':
        return renderHabilidades();
      case 'equipamento':
        return renderEquipamento();
      case 'magias':
        return renderMagias();
      case 'rolagens':
        return renderRolagens();
      case 'aparencia':
        return renderAparencia();
    }
  };

  return (
    <section className={embedded ? 'character-editor' : 'page'}>
      <p className="eyebrow">{id ? 'Editando ficha' : 'Nova ficha'}</p>
      <p className="sheet-origin">{role === 'MESTRE' ? 'Ficha do mestre · só você edita' : 'Sua ficha · só você edita'}</p>
      {embedded ? (
        <h2>{id ? 'Ajustar personagem' : 'Forjar novo personagem'}</h2>
      ) : (
        <h1>{id ? 'Ajustar personagem' : 'Forjar novo personagem'}</h1>
      )}

      <form
        className="form card character-sheet-form"
        onSubmit={(e) => {
          e.preventDefault();
          save();
        }}
      >
        <p className="required-legend">
          Campos marcados com <span className="required-mark" aria-hidden="true" /> são obrigatórios.
          {id && ' Ao salvar, só as abas alteradas são gravadas.'}
        </p>

        <SwipeTabs tabs={tabs} active={tab} onChange={setTab} label="Seções da ficha" idPrefix="character-sheet">
          {renderTab()}
        </SwipeTabs>

        {saveError && <p className="form-error save-error" role="alert">{saveError}</p>}
        <div className="actions">
          <button type="button" className="btn btn-ghost" onClick={cancel}>
            Cancelar
          </button>
          <button type="submit" className="btn btn-primary" disabled={saving || (Boolean(id) && !dirty)}>
            {saving ? 'Salvando...' : 'Salvar ficha'}
          </button>
        </div>
      </form>
    </section>
  );
}

export default function CharacterForm() {
  const { id } = useParams();
  const navigate = useNavigate();

  return (
    <CharacterEditor id={id} onSaved={() => navigate('/fichas')} onCancel={() => navigate('/fichas')} />
  );
}
