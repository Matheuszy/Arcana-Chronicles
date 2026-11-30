import { useCallback, useEffect, useId, useRef, useState } from 'react';
import {
  ATTRIBUTE_DICE_PER_ROLL,
  ATTRIBUTE_KEYS,
  ATTRIBUTE_LABEL,
  SheetRoll,
  SheetRollType,
  attributeFromDice,
} from '../../types/character';
import './SheetRolls.css';

interface SheetRollHistoryProps {
  load: () => Promise<SheetRoll[]>;
  refreshKey?: string | number;
  headingLevel?: 4 | 5;
}

interface RollGroup {
  id: string;
  title: string;
  types: SheetRollType[];
  empty: string;
}

const ROLL_GROUPS: RollGroup[] = [
  {
    id: 'atributos',
    title: 'Atributos',
    types: ['ATRIBUTOS'],
    empty: 'Nenhuma rolagem de atributos registrada. Elas só acontecem na criação da ficha.',
  },
  { id: 'vida', title: 'Vida', types: ['VIDA', 'DADOS_DE_VIDA'], empty: 'Nenhuma rolagem de vida registrada.' },
  { id: 'moedas', title: 'Moedas', types: ['MOEDAS'], empty: 'Nenhuma rolagem de moedas registrada.' },
];

const formatTime = (value: string) =>
  new Date(value).toLocaleString('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' });

function AttributeRollEntry({ roll }: { roll: SheetRoll }) {
  const [title] = roll.descricao.split(':');
  return (
    <>
      <span>
        <strong>{title}</strong> · soma {roll.total}
      </span>
      <ul className="sheet-roll-attributes">
        {ATTRIBUTE_KEYS.map((key, index) => {
          const dice = roll.resultados.slice(index * ATTRIBUTE_DICE_PER_ROLL, (index + 1) * ATTRIBUTE_DICE_PER_ROLL);
          const discarded = dice.indexOf(Math.min(...dice));
          return (
            <li key={key}>
              {ATTRIBUTE_LABEL[key]} <strong>{attributeFromDice(dice)}</strong>{' '}
              <span className="sheet-roll-dice">
                [
                {dice.map((die, dieIndex) => (
                  <span key={dieIndex}>
                    {dieIndex > 0 && ', '}
                    {dieIndex === discarded ? <s title="Dado descartado">{die}</s> : die}
                  </span>
                ))}
                ]
              </span>
            </li>
          );
        })}
      </ul>
    </>
  );
}

export default function SheetRollHistory({ load, refreshKey, headingLevel = 4 }: SheetRollHistoryProps) {
  const [rolls, setRolls] = useState<SheetRoll[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const loadRef = useRef(load);
  loadRef.current = load;
  const Heading = headingLevel === 4 ? 'h4' : 'h5';
  const baseId = useId();

  const refresh = useCallback(() => {
    setLoading(true);
    setError(null);
    loadRef.current()
      .then(setRolls)
      .catch((e: unknown) => setError(e instanceof Error ? e.message : 'Não foi possível carregar o histórico.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(refresh, [refresh, refreshKey]);

  if (loading) return <p className="sheet-roll-empty">Carregando histórico...</p>;
  if (error) {
    return (
      <p className="hit-point-error" role="alert">
        {error}{' '}
        <button type="button" className="btn btn-ghost" onClick={refresh}>
          Tentar de novo
        </button>
      </p>
    );
  }

  return (
    <div className="sheet-roll-groups">
      {ROLL_GROUPS.map((group) => {
        const groupRolls = rolls.filter((roll) => group.types.includes(roll.tipo));
        const headingId = `${baseId}-${group.id}`;
        return (
          <section key={group.id} className="sheet-roll-group" aria-labelledby={headingId}>
            <Heading id={headingId} className="sheet-roll-group-title">
              {group.title}
            </Heading>
            {groupRolls.length === 0 ? (
              <p className="sheet-roll-empty">{group.empty}</p>
            ) : (
              <ol className="sheet-roll-history">
                {groupRolls.map((roll) => (
                  <li key={roll.id}>
                    <span className="sheet-roll-time">{formatTime(roll.createdAt)}</span>
                    {roll.tipo === 'ATRIBUTOS' ? (
                      <AttributeRollEntry roll={roll} />
                    ) : (
                      <span>
                        {roll.descricao} · {roll.expressao} [{roll.resultados.join(', ')}] ={' '}
                        <strong>{roll.total}</strong>
                      </span>
                    )}
                  </li>
                ))}
              </ol>
            )}
          </section>
        );
      })}
    </div>
  );
}
