import { useState } from 'react';
import Modal from '../../components/ui/Modal';
import SwipeTabs from '../../components/ui/SwipeTabs';
import CharacterPhoto from '../../components/sheet/CharacterPhoto';
import {
  ATTRIBUTE_KEYS,
  ATTRIBUTE_LABEL,
  Character,
  COINS,
  DEATH_SAVE_MARKS,
  DEFAULT_HIT_DIE,
  equipmentPackName,
  carriedLoad,
  LOAD_LEVEL_LABEL,
  loadLevel,
  EMPTY_APPEARANCE,
  itemLabel,
  itemTotalWeight,
  totalArmorClass,
  SheetRoll,
  SHEET_TAB_LABEL,
  SHEET_TABS,
  SheetTab,
  KIND_LABEL,
  MOVEMENT_TYPE_LABEL,
  PERSONALITY_FIELDS,
  PROFICIENCY_LISTS,
  SKILL_ATTRIBUTE,
  SKILL_LABEL,
  SkillKey,
  attributeModifier,
  attributeRollModifier,
  formatClasses,
  formatModifier,
  formatWeight,
  passivePerception,
  remainingSpellSlots,
  skillRollModifier,
  SPELL_CIRCLES,
  totalSpellSlots,
} from '../../types/character';
import { RollRequest } from '../../types/chat';
import HitPointRolls from '../../components/sheet/HitPointRolls';
import ExtraArmorClass from '../../components/sheet/ExtraArmorClass';
import CoinAdder from '../../components/sheet/CoinAdder';
import SheetRollHistory from '../../components/sheet/SheetRollHistory';
import SheetWeapon from './SheetWeapon';
import SpellDetails from '../../components/sheet/SpellDetails';
import './CharacterSheet.css';

const SKILL_KEYS = Object.keys(SKILL_LABEL) as SkillKey[];

const ABILITY_SECTIONS = [
  { key: 'habilidades', title: 'Habilidades' },
  { key: 'habilidadesRaca', title: 'Habilidades de raça' },
  { key: 'talentos', title: 'Talentos' },
] as const;

interface CharacterSheetProps {
  character: Character;
  origin?: string;
  onEdit?: () => void;
  onClose: () => void;
  onRoll?: (request: RollRequest) => void;
  rollDisabledReason?: string | null;
  onCharacterUpdated?: (character: Character) => void;
  loadRollHistory?: () => Promise<SheetRoll[]>;
  loadPhoto?: () => Promise<Blob | null>;
}

export default function CharacterSheet({
  character,
  origin,
  onEdit,
  onClose,
  onRoll,
  rollDisabledReason = null,
  onCharacterUpdated,
  loadRollHistory,
  loadPhoto,
}: CharacterSheetProps) {
  const [lastRollId, setLastRollId] = useState<string | null>(null);
  const [tab, setTab] = useState<SheetTab>('atributos');
  const tabs = SHEET_TABS.filter((entry) => entry !== 'rolagens' || Boolean(onCharacterUpdated || loadRollHistory)).map(
    (entry) => ({ id: entry, label: SHEET_TAB_LABEL[entry] }),
  );
  const hitDiceClasses = (character.classes ?? []).filter((entry) => entry.nivel > 0);
  const classLine = [character.raca, formatClasses(character.classes ?? []), character.alinhamento]
    .filter(Boolean)
    .join(' · ');
  const savingThrows = character.savingThrows ?? {};
  const skills = character.skills ?? {};
  const items = character.items ?? [];
  const appearance = character.aparencia ?? EMPTY_APPEARANCE;
  const load = character.carga ?? carriedLoad(character);
  const appearanceFacts = [
    { label: 'Idade', value: appearance.idade },
    { label: 'Altura', value: appearance.alturaM != null ? `${appearance.alturaM.toLocaleString('pt-BR')} m` : '' },
    { label: 'Peso', value: appearance.pesoKg != null ? formatWeight(appearance.pesoKg) : '' },
    { label: 'Olhos', value: appearance.olhos },
    { label: 'Pele', value: appearance.pele },
    { label: 'Cabelo', value: appearance.cabelo },
  ].filter(({ value }) => Boolean(value));
  const equipment = character.equipamentos ?? [];
  const weapons = equipment.filter((entry) => entry.tipo === 'ARMA');
  const armors = equipment.filter((entry) => entry.tipo === 'ARMADURA');
  const spells = character.spells ?? [];
  const slots = SPELL_CIRCLES.filter((circle) => totalSpellSlots(character, circle) > 0);
  const cantrips = spells.filter((spell) => spell.level === 0);
  const spellsByCircle = SPELL_CIRCLES.map(Number)
    .map((level) => ({ level, list: spells.filter((spell) => spell.level === level) }))
    .filter((group) => group.list.length > 0);

  return (
    <Modal
      title={character.name}
      size="lg"
      placement={onRoll ? 'side' : 'center'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Fechar
          </button>
          {onEdit && (
            <button type="button" className="btn btn-primary" onClick={onEdit}>
              Editar ficha
            </button>
          )}
        </>
      }
    >
      <article className="paper-sheet">
        <header className="paper-sheet-head">
          <div>
            <p className="paper-sheet-kind">
              {KIND_LABEL[character.kind]}
              {classLine && ` · ${classLine}`}
            </p>
            {origin && <p className="paper-sheet-origin">{origin}</p>}
            {loadLevel(load) !== 'NORMAL' && (
              <p className={`paper-load-flag paper-load-flag--${loadLevel(load).toLowerCase()}`} role="status">
                <span aria-hidden="true">🎒</span> {LOAD_LEVEL_LABEL[loadLevel(load)]}
              </p>
            )}
          </div>
        </header>

        <SwipeTabs tabs={tabs} active={tab} onChange={setTab} label="Seções da ficha" className="paper-tabs">
          {tab === 'atributos' && (
            <>
              <div className="paper-vitals">
                <div className="paper-vital">
                  <span className="paper-vital-label">Nível</span>
                  <strong>{character.level}</strong>
                </div>
                <div className="paper-vital">
                  <span className="paper-vital-label">Vida</span>
                  <strong>
                    {character.hpCurrent}/{character.hpMax}
                  </strong>
                </div>
                {character.vidaTemporaria != null && (
                  <div className="paper-vital">
                    <span className="paper-vital-label">Vida temporária</span>
                    <strong>{character.vidaTemporaria}</strong>
                  </div>
                )}
                <div className="paper-vital">
                  <span className="paper-vital-label">Defesa</span>
                  <strong>{totalArmorClass(character)}</strong>
                  {(character.caAdicional ?? 0) > 0 && (
                    <span className="paper-vital-detail">
                      {character.armorClass} + {character.caAdicional} adicional
                    </span>
                  )}
                  {onCharacterUpdated && (
                    <ExtraArmorClass key={character.caAdicional ?? 0} character={character} onUpdated={onCharacterUpdated} />
                  )}
                </div>
                <div className="paper-vital">
                  <span className="paper-vital-label">Deslocamento</span>
                  <strong>{character.deslocamento != null ? `${character.deslocamento} m` : '—'}</strong>
                  {(character.deslocamentosAdicionais ?? []).length > 0 && (
                    <ul className="paper-movements">
                      {(character.deslocamentosAdicionais ?? []).map((movement, index) => (
                        <li key={`${movement.tipo}-${index}`}>
                          {MOVEMENT_TYPE_LABEL[movement.tipo]} {movement.metros} m
                          {(movement.origem || movement.temporario) && (
                            <span className="paper-movement-detail">
                              {' '}
                              ({[movement.origem, movement.temporario ? 'temporário' : null].filter(Boolean).join(', ')})
                            </span>
                          )}
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
                <div className="paper-vital">
                  <span className="paper-vital-label">Proficiência</span>
                  <strong>{formatModifier(character.proficiencyBonus ?? 0)}</strong>
                </div>
                <div className="paper-vital">
                  <span className="paper-vital-label">Percepção passiva</span>
                  <strong>{character.percepcaoPassiva ?? passivePerception(character)}</strong>
                </div>
                <div className={`paper-vital ${character.inspiracao ? 'paper-vital--inspired' : ''}`}>
                  <span className="paper-vital-label">Inspiração</span>
                  <strong>{character.inspiracao ? 'Sim' : 'Não'}</strong>
                </div>
                <div className="paper-vital">
                  <span className="paper-vital-label">Contra a morte</span>
                  <DeathSaveMarks label="Sucessos" tone="success" count={character.sucessosContraMorte ?? 0} />
                  <DeathSaveMarks label="Falhas" tone="failure" count={character.falhasContraMorte ?? 0} />
                </div>
              </div>

              {hitDiceClasses.length > 0 && (
                <p className="paper-text paper-hit-dice">
                  <strong>Dados de vida:</strong>{' '}
                  {hitDiceClasses
                    .map(
                      (entry) =>
                        `${entry.classe} ${entry.dadosVidaDisponiveis ?? entry.nivel}/${entry.nivel} d${entry.dadoVida ?? DEFAULT_HIT_DIE}`,
                    )
                    .join(' · ')}
                </p>
              )}

              <h3 className="paper-title">Atributos</h3>
              <div className="paper-attributes">
                {ATTRIBUTE_KEYS.map((key) => {
                  const proficient = savingThrows[key] !== undefined;
                  return (
                    <div key={key} className={`paper-attribute ${proficient ? 'paper-attribute--proficient' : ''}`}>
                      <span className="paper-attribute-name">{ATTRIBUTE_LABEL[key]}</span>
                      <strong className="paper-attribute-mod">
                        {formatModifier(attributeModifier(character.attributes[key]))}
                      </strong>
                      <span className="paper-attribute-score">{character.attributes[key]}</span>
                      {proficient && (
                        <span className="paper-attribute-save">
                          Salvaguarda {formatModifier(attributeRollModifier(character, key))}
                        </span>
                      )}
                    </div>
                  );
                })}
              </div>

              <h3 className="paper-title">Perícias</h3>
              <ul className="paper-skills">
                {SKILL_KEYS.map((skill) => {
                  const proficient = skills[skill] !== undefined;
                  return (
                    <li key={skill} className={proficient ? 'paper-skill paper-skill--proficient' : 'paper-skill'}>
                      <span className="paper-skill-mark" aria-label={proficient ? 'Proficiente' : 'Sem proficiência'}>
                        {proficient ? '●' : '○'}
                      </span>
                      <span className="paper-skill-name">{SKILL_LABEL[skill]}</span>
                      <span className="paper-skill-attr">{ATTRIBUTE_LABEL[SKILL_ATTRIBUTE[skill]].slice(0, 3)}</span>
                      <strong>{formatModifier(skillRollModifier(character, skill))}</strong>
                    </li>
                  );
                })}
              </ul>

            </>
          )}
          {tab === 'equipamento' && (
            <div className="paper-inventory">
              <section className="paper-inventory-block" aria-labelledby="sheet-weapons">
                <h4 id="sheet-weapons">Armas</h4>
                {onRoll && rollDisabledReason && weapons.length > 0 && (
                  <p className="paper-roll-blocked">{rollDisabledReason}</p>
                )}
                {weapons.length > 0 ? (
                  <ul className="paper-equipment-list">
                    {weapons.map((weapon, index) => (
                      <SheetWeapon
                        key={`${weapon.nome}-${index}`}
                        weapon={weapon}
                        character={character}
                        onRoll={onRoll}
                        rollDisabled={Boolean(rollDisabledReason)}
                      />
                    ))}
                  </ul>
                ) : (
                  <p className="paper-text paper-empty">Nenhuma arma na ficha.</p>
                )}
              </section>

              <section className="paper-inventory-block" aria-labelledby="sheet-armors">
                <h4 id="sheet-armors">Armaduras</h4>
                {armors.length > 0 ? (
                  <ul className="paper-equipment-list">
                    {armors.map((armor, index) => (
                      <li key={`${armor.nome}-${index}`} className="paper-equipment">
                        <div className="paper-equipment-head">
                          <strong>{armor.nome}</strong>
                          {armor.classeArmadura != null && <span className="paper-tag">CA {armor.classeArmadura}</span>}
                          {armor.pesoKg != null && <span className="paper-tag">{formatWeight(armor.pesoKg)}</span>}
                        </div>
                        {armor.propriedades && <p className="paper-equipment-props">{armor.propriedades}</p>}
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="paper-text paper-empty">Nenhuma armadura na ficha.</p>
                )}
              </section>

              <section className="paper-inventory-block" aria-labelledby="sheet-coins">
                <h4 id="sheet-coins">Moedas</h4>
                <ul className="paper-coins">
                  {COINS.map(({ field, label, short }) => (
                    <li key={field}>
                      <span title={label}>{short}</span>
                      <strong>{character[field] ?? 0}</strong>
                    </li>
                  ))}
                </ul>
                {onCharacterUpdated && <CoinAdder character={character} onUpdated={onCharacterUpdated} />}
              </section>

              <section className="paper-inventory-block" aria-labelledby="sheet-items">
                <h4 id="sheet-items">Itens</h4>
                {character.pacoteEquipamento && (
                  <p className="paper-text paper-hint">Pacote: {equipmentPackName(character.pacoteEquipamento)}</p>
                )}
                {items.length > 0 ? (
                  <ul className="paper-items">
                    {items.map((item, index) => {
                      const weight = itemTotalWeight(item);
                      return (
                        <li key={`${item.nome}-${index}`}>
                          {itemLabel(item)}
                          {weight !== null && <span className="paper-item-weight"> · {formatWeight(weight)}</span>}
                        </li>
                      );
                    })}
                  </ul>
                ) : (
                  <p className="paper-text paper-empty">Nenhum item na ficha.</p>
                )}
              </section>
            </div>

          )}
          {tab === 'magias' && (
            <>
              <h3 className="paper-title">Truques</h3>
              <p className="paper-text paper-hint">Uso livre: não gastam espaços de magia.</p>
              {cantrips.length > 0 ? (
                <ul className="paper-spells">
                  {cantrips.map((spell, index) => (
                    <li key={`${spell.name}-${index}`}>
                      <strong>{spell.name}</strong>
                      <SpellDetails spell={spell} />
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="paper-text paper-empty">Nenhum truque na ficha.</p>
              )}

              <h3 className="paper-title">Magias</h3>
              {slots.length > 0 && (
                <div className="paper-slots">
                  {slots.map((circle) => (
                    <span
                      key={circle}
                      className={`paper-slot ${remainingSpellSlots(character, circle) === 0 ? 'paper-slot--empty' : ''}`}
                    >
                      {circle}º círculo: {remainingSpellSlots(character, circle)}/{totalSpellSlots(character, circle)}
                    </span>
                  ))}
                </div>
              )}
              {spellsByCircle.length === 0 ? (
                <p className="paper-text paper-empty">Nenhuma magia na ficha.</p>
              ) : (
                spellsByCircle.map((group) => (
                  <div key={group.level} className="paper-spell-group">
                    <h4>{`${group.level}º círculo`}</h4>
                    <ul className="paper-spells">
                      {group.list.map((spell, index) => (
                        <li key={`${spell.name}-${index}`}>
                          <strong>{spell.name}</strong>
                          <SpellDetails spell={spell} />
                        </li>
                      ))}
                    </ul>
                  </div>
                ))
              )}

            </>
          )}
          {tab === 'habilidades' && (
            <>
              {ABILITY_SECTIONS.map(({ key, title }) => {
                const abilities = character[key] ?? [];
                if (abilities.length === 0) return null;
                return (
                  <section key={key} aria-labelledby={`sheet-${key}`}>
                    <h3 id={`sheet-${key}`} className="paper-title">
                      {title}
                    </h3>
                    <ul className="paper-abilities">
                      {abilities.map((ability, index) => (
                        <li key={`${ability.nome}-${index}`} className="paper-ability">
                          <strong className="paper-ability-name">{ability.nome}</strong>
                          {ability.descricao && <p className="paper-ability-description">{ability.descricao}</p>}
                        </li>
                      ))}
                    </ul>
                  </section>
                );
              })}

              <h3 className="paper-title">Idiomas e proficiências</h3>
              <div className="paper-inventory paper-proficiencies">
                {PROFICIENCY_LISTS.map(({ key, label, empty }) => {
                  const entries = character[key] ?? [];
                  return (
                    <section key={key} className="paper-inventory-block" aria-labelledby={`sheet-${key}`}>
                      <h4 id={`sheet-${key}`}>{label}</h4>
                      {entries.length > 0 ? (
                        <p className="paper-text">{entries.join(', ')}</p>
                      ) : (
                        <p className="paper-text paper-empty">{empty}</p>
                      )}
                    </section>
                  );
                })}
              </div>

            </>
          )}
          {tab === 'personagem' && (
            <>
              {(character.antecedente || PERSONALITY_FIELDS.some(({ key }) => character[key])) && (
                <>
                  <h3 className="paper-title">Antecedente e personalidade</h3>
                  {character.antecedente && (
                    <p className="paper-text">
                      <strong>Antecedente:</strong> {character.antecedente}
                    </p>
                  )}
                  <dl className="paper-personality">
                    {PERSONALITY_FIELDS.filter(({ key }) => character[key]).map(({ key, label }) => (
                      <div key={key}>
                        <dt>{label}</dt>
                        <dd className="paper-text">{character[key]}</dd>
                      </div>
                    ))}
                  </dl>
                </>
              )}

              <h3 className="paper-title">História</h3>
              <p className="paper-text">{character.backstory || 'Nenhuma história registrada.'}</p>
            </>
          )}
          {tab === 'rolagens' && (
            <>
                <h3 className="paper-title">Vida e rolagens</h3>
                <div className="paper-rolls">
                  {onCharacterUpdated && (
                    <HitPointRolls
                      character={character}
                      onRolled={(updated, roll) => {
                        setLastRollId(roll.id);
                        onCharacterUpdated(updated);
                      }}
                    />
                  )}
                  {loadRollHistory && (
                    <section className="paper-inventory-block" aria-labelledby="sheet-roll-history">
                      <h4 id="sheet-roll-history">Histórico de rolagens</h4>
                      <SheetRollHistory load={loadRollHistory} refreshKey={`${character.id}-${lastRollId ?? ""}`} headingLevel={5} />
                    </section>
                  )}
                </div>
            </>

          )}
          {tab === 'aparencia' && (
            <>
              <h3 className="paper-title">Aparência</h3>
              {loadPhoto && <CharacterPhoto name={character.name} load={loadPhoto} variant="paper" />}
              {appearanceFacts.length > 0 ? (
                <dl className="paper-appearance">
                  {appearanceFacts.map(({ label, value }) => (
                    <div key={label}>
                      <dt>{label}</dt>
                      <dd>{value}</dd>
                    </div>
                  ))}
                </dl>
              ) : (
                !appearance.descricao && <p className="paper-text paper-empty">Nenhuma descrição física registrada.</p>
              )}
              {appearance.descricao && <p className="paper-text">{appearance.descricao}</p>}

              <h3 className="paper-title">Carga</h3>
              <p className="paper-text">
                <strong>{formatWeight(load.totalKg)}</strong> de {formatWeight(load.capacidadeKg)} (Força{' '}
                {character.attributes.forca} × 7,5 kg)
              </p>
              <p className="paper-text paper-hint">
                Armas e armaduras {formatWeight(load.equipamentosKg)} · Itens {formatWeight(load.itensKg)} · Moedas{' '}
                {formatWeight(load.moedasKg)}
                {appearance.pesoKg != null &&
                  ` · Com o personagem: ${formatWeight(Math.round((appearance.pesoKg + load.totalKg) * 100) / 100)}`}
              </p>
              {load.acimaDaCapacidade && (
                <p className="paper-text paper-warning" role="status">
                  Acima da capacidade de carga. Empurrar, arrastar ou erguer vai até{' '}
                  {formatWeight(load.limiteParaEmpurrarKg)}, com deslocamento de no máximo 1,5 m.
                </p>
              )}
              {load.semPeso > 0 && (
                <p className="paper-text paper-hint">
                  {load.semPeso === 1 ? '1 entrada sem peso não entra' : `${load.semPeso} entradas sem peso não entram`} na
                  conta.
                </p>
              )}
            </>
          )}
        </SwipeTabs>
      </article>
    </Modal>
  );
}

function DeathSaveMarks({ label, tone, count }: { label: string; tone: 'success' | 'failure'; count: number }) {
  return (
    <span className={`paper-death-saves paper-death-saves--${tone}`} aria-label={`${label}: ${count} de ${DEATH_SAVE_MARKS}`}>
      <span aria-hidden="true">{label}</span>
      {Array.from({ length: DEATH_SAVE_MARKS }, (_, mark) => (
        <span key={mark} aria-hidden="true" className={`paper-death-mark ${mark < count ? 'filled' : ''}`} />
      ))}
    </span>
  );
}
