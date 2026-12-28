import { ArenaEffects } from '../../../types/combat';

export type EffectLayer = 'SOMBRA' | 'NEVOA' | 'CHUVA' | 'NEVE' | 'BRASAS';

export const EFFECT_LAYERS: EffectLayer[] = ['SOMBRA', 'NEVOA', 'CHUVA', 'NEVE', 'BRASAS'];

export const EFFECT_FIELD: Record<EffectLayer, keyof ArenaEffects> = {
  SOMBRA: 'sombra',
  NEVOA: 'nevoa',
  CHUVA: 'chuva',
  NEVE: 'neve',
  BRASAS: 'brasas',
};

const EFFECT_ICON: Record<EffectLayer, string> = {
  SOMBRA: '🌑',
  NEVOA: '🌫',
  CHUVA: '🌧',
  NEVE: '❄',
  BRASAS: '🔥',
};

const LAYER_GROUPS: { label: string; layers: EffectLayer[] }[] = [
  { label: 'Cobertura', layers: ['SOMBRA', 'NEVOA'] },
  { label: 'Clima', layers: ['CHUVA', 'NEVE', 'BRASAS'] },
];
export type EffectMode = 'PINTAR' | 'APAGAR';
export type BrushSize = 1 | 3 | 5;

export const BRUSH_SIZES: BrushSize[] = [1, 3, 5];

export const EFFECT_LAYER_LABEL: Record<EffectLayer, string> = {
  SOMBRA: 'Sombra',
  NEVOA: 'Névoa',
  CHUVA: 'Chuva',
  NEVE: 'Neve',
  BRASAS: 'Brasas',
};

interface EffectsPanelProps {
  layer: EffectLayer;
  mode: EffectMode;
  brush: BrushSize;
  live: boolean;
  pending: boolean;
  disabled: boolean;
  layerEmpty: boolean;
  allEmpty: boolean;
  onLayer: (layer: EffectLayer) => void;
  onMode: (mode: EffectMode) => void;
  onBrush: (brush: BrushSize) => void;
  onLive: (live: boolean) => void;
  onCoverAll: () => void;
  onClearLayer: () => void;
  onClearAll: () => void;
  onApply: () => void;
  onDiscard: () => void;
}

export default function EffectsPanel({
  layer,
  mode,
  brush,
  live,
  pending,
  disabled,
  layerEmpty,
  allEmpty,
  onLayer,
  onMode,
  onBrush,
  onLive,
  onCoverAll,
  onClearLayer,
  onClearAll,
  onApply,
  onDiscard,
}: EffectsPanelProps) {
  return (
    <div className="arena-effects" role="group" aria-label="Efeitos do mapa">
      {LAYER_GROUPS.map((group) => (
        <div key={group.label} className="arena-tool-group" role="group" aria-label={group.label}>
          <span className="arena-effects-label muted">{group.label}</span>
          {group.layers.map((option) => (
            <button
              key={option}
              type="button"
              className={`btn btn-ghost ${layer === option ? 'is-active' : ''}`}
              aria-pressed={layer === option}
              onClick={() => onLayer(option)}
            >
              {EFFECT_ICON[option]} {EFFECT_LAYER_LABEL[option]}
            </button>
          ))}
        </div>
      ))}
      <div className="arena-tool-group" role="group" aria-label="Pincel ou borracha">
        <button
          type="button"
          className={`btn btn-ghost ${mode === 'PINTAR' ? 'is-active' : ''}`}
          aria-pressed={mode === 'PINTAR'}
          onClick={() => onMode('PINTAR')}
        >
          🖌 Pincel
        </button>
        <button
          type="button"
          className={`btn btn-ghost ${mode === 'APAGAR' ? 'is-active' : ''}`}
          aria-pressed={mode === 'APAGAR'}
          onClick={() => onMode('APAGAR')}
        >
          🧽 Borracha
        </button>
      </div>
      <div className="arena-tool-group" role="group" aria-label="Tamanho do pincel">
        {BRUSH_SIZES.map((size) => (
          <button
            key={size}
            type="button"
            className={`btn btn-ghost ${brush === size ? 'is-active' : ''}`}
            aria-pressed={brush === size}
            aria-label={`Pincel de ${size} por ${size} quadrados`}
            onClick={() => onBrush(size)}
          >
            {size}×{size}
          </button>
        ))}
      </div>
      <div className="arena-tool-group" role="group" aria-label="Arena inteira">
        <button type="button" className="btn btn-ghost" disabled={disabled} onClick={onCoverAll}>
          Cobrir com {EFFECT_LAYER_LABEL[layer].toLowerCase()}
        </button>
        <button type="button" className="btn btn-ghost" disabled={disabled || layerEmpty} onClick={onClearLayer}>
          Limpar {EFFECT_LAYER_LABEL[layer].toLowerCase()}
        </button>
        <button type="button" className="btn btn-ghost" disabled={disabled || allEmpty} onClick={onClearAll}>
          Limpar todos os efeitos
        </button>
      </div>
      <label className="arena-effects-live">
        <input type="checkbox" checked={live} onChange={(e) => onLive(e.target.checked)} />
        Aplicar na hora
      </label>
      {!live && (
        <div className="arena-tool-group arena-effects-draft">
          <span className="muted">{pending ? 'Rascunho só seu, ainda não aplicado.' : 'Pinte e depois aplique.'}</span>
          <button type="button" className="btn btn-primary" disabled={disabled || !pending} onClick={onApply}>
            Aplicar
          </button>
          <button type="button" className="btn btn-ghost" disabled={!pending} onClick={onDiscard}>
            Descartar
          </button>
        </div>
      )}
    </div>
  );
}
