import { useCallback, useState } from 'react';
import { ChatMessage } from '../../types/chat';
import { ArenaPing, Combat, CombatArrival, CombatSummary, SharedRuler } from '../../types/combat';

export interface ReceivedArrival extends CombatArrival {
  key: string;
}

export interface ReceivedPing extends ArenaPing {
  key: string;
}

function sameRulerOwner(a: SharedRuler, b: SharedRuler): boolean {
  return a.combateId === b.combateId && a.autorId === b.autorId;
}

export function useCombat() {
  const [combats, setCombats] = useState<Combat[]>([]);
  const [summaries, setSummaries] = useState<CombatSummary[]>([]);
  const [arrival, setArrival] = useState<ReceivedArrival | null>(null);
  const [ping, setPing] = useState<ReceivedPing | null>(null);
  const [rulers, setRulers] = useState<SharedRuler[]>([]);

  const handleMessage = useCallback((msg: ChatMessage): boolean => {
    if (msg.type === 'COMBATE_ENTRADA') {
      if (msg.entradaNoCombate && msg.entradaNoCombate.nomes.length > 0) {
        const arrival = msg.entradaNoCombate;
        setArrival({ ...arrival, key: msg.id ?? `${arrival.combateId}-${msg.createdAt ?? arrival.nomes.join('-')}` });
      }
      return true;
    }
    if (msg.type === 'ARENA_MARCADOR') {
      if (msg.marcador) setPing({ ...msg.marcador, key: msg.id ?? `${msg.marcador.x}-${msg.marcador.y}-${Date.now()}` });
      return true;
    }
    if (msg.type === 'ARENA_REGUA') {
      const ruler = msg.regua;
      if (ruler) {
        setRulers((current) => {
          const others = current.filter((r) => !sameRulerOwner(r, ruler));
          return ruler.origem ? [...others, ruler] : others;
        });
      }
      return true;
    }
    if (msg.type !== 'COMBATE') return false;
    const ongoing = new Set((msg.combates?.completos ?? []).map((c) => c.id));
    setRulers((current) => {
      const kept = current.filter((r) => ongoing.has(r.combateId));
      return kept.length === current.length ? current : kept;
    });
    setCombats(msg.combates?.completos ?? []);
    setSummaries(msg.combates?.resumos ?? []);
    return true;
  }, []);

  const reset = useCallback(() => {
    setCombats([]);
    setSummaries([]);
    setArrival(null);
    setPing(null);
    setRulers([]);
  }, []);

  return { combats, summaries, arrival, ping, rulers, handleMessage, reset };
}
