import { ChangeEvent, useRef, useState } from 'react';
import {
  ARENA_BACKGROUND_MAX_SIDE,
  ARENA_MAX_SIDE,
  ARENA_MIN_SIDE,
  ArenaConfig,
  ArenaState,
  GRID_MAX_CELL_PX,
  GRID_MIN_CELL_PX,
  GridCalibration,
} from '../../../types/combat';
import { gridSize } from './arenaGeometry';

interface ArenaSettingsProps {
  arena: ArenaState;
  draft: GridCalibration | null;
  disabled: boolean;
  uploading: boolean;
  onDraftChange: (draft: GridCalibration) => void;
  onApplySize: (config: ArenaConfig) => void;
  onApplyCalibration: (calibration: GridCalibration) => void;
  onUpload: (file: File, prepare: boolean) => void;
  onRemoveBackground: () => void;
  onCancel: () => void;
}

const parseMeters = (text: string) => Number(text.replace(',', '.'));
const metersValid = (value: number) => value >= 0.5 && value <= 10;
const formatMetersInput = (value: number) => String(value).replace('.', ',');

function normalize(draft: GridCalibration): GridCalibration {
  const quadradoPx = Math.max(GRID_MIN_CELL_PX, Math.min(GRID_MAX_CELL_PX, Math.round(draft.quadradoPx)));
  const offset = (value: number) => Math.max(0, Math.min(quadradoPx - 1, Math.round(value)));
  return {
    ...draft,
    quadradoPx,
    deslocamentoXPx: offset(draft.deslocamentoXPx),
    deslocamentoYPx: offset(draft.deslocamentoYPx),
  };
}

function SizeFields({
  arena,
  disabled,
  onApply,
  onCancel,
}: {
  arena: ArenaConfig;
  disabled: boolean;
  onApply: (config: ArenaConfig) => void;
  onCancel: () => void;
}) {
  const [largura, setLargura] = useState(String(arena.largura));
  const [altura, setAltura] = useState(String(arena.altura));
  const [metros, setMetros] = useState(formatMetersInput(arena.metrosPorQuadrado));
  const parsed = { largura: Number(largura), altura: Number(altura), metrosPorQuadrado: parseMeters(metros) };
  const sideValid = (value: number) => Number.isInteger(value) && value >= ARENA_MIN_SIDE && value <= ARENA_MAX_SIDE;
  const valid = sideValid(parsed.largura) && sideValid(parsed.altura) && metersValid(parsed.metrosPorQuadrado);

  return (
    <form
      className="arena-settings-form"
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

function CalibrationFields({
  arena,
  draft,
  disabled,
  onChange,
  onApply,
  onCancel,
}: {
  arena: ArenaState;
  draft: GridCalibration;
  disabled: boolean;
  onChange: (draft: GridCalibration) => void;
  onApply: (calibration: GridCalibration) => void;
  onCancel: () => void;
}) {
  const [metros, setMetros] = useState(formatMetersInput(draft.metrosPorQuadrado));
  const background = arena.fundo;
  if (!background) return null;
  const update = (partial: Partial<GridCalibration>) => onChange(normalize({ ...draft, ...partial }));
  const size = gridSize({ ...background, ...draft });
  const metersOk = metersValid(parseMeters(metros));

  return (
    <form
      className="arena-settings-form"
      onSubmit={(e) => {
        e.preventDefault();
        if (metersOk) onApply(draft);
      }}
    >
      <div className="field arena-settings-wide">
        <label htmlFor="arena-quadrado">Tamanho do quadrado na imagem: {draft.quadradoPx} px</label>
        <div className="arena-stepper">
          <button
            type="button"
            className="btn btn-ghost"
            aria-label="Diminuir o quadrado"
            onClick={() => update({ quadradoPx: draft.quadradoPx - 1 })}
          >
            −
          </button>
          <input
            id="arena-quadrado"
            type="range"
            min={GRID_MIN_CELL_PX}
            max={GRID_MAX_CELL_PX}
            value={draft.quadradoPx}
            onChange={(e) => update({ quadradoPx: Number(e.target.value) })}
          />
          <button
            type="button"
            className="btn btn-ghost"
            aria-label="Aumentar o quadrado"
            onClick={() => update({ quadradoPx: draft.quadradoPx + 1 })}
          >
            +
          </button>
        </div>
      </div>
      <div className="field">
        <span className="arena-settings-label" id="arena-deslocamento-x">
          Deslocar na horizontal: {draft.deslocamentoXPx} px
        </span>
        <div className="arena-stepper" role="group" aria-labelledby="arena-deslocamento-x">
          <button
            type="button"
            className="btn btn-ghost"
            aria-label="Mover a grade para a esquerda"
            onClick={() => update({ deslocamentoXPx: draft.deslocamentoXPx - 1 })}
          >
            ←
          </button>
          <button
            type="button"
            className="btn btn-ghost"
            aria-label="Mover a grade para a direita"
            onClick={() => update({ deslocamentoXPx: draft.deslocamentoXPx + 1 })}
          >
            →
          </button>
        </div>
      </div>
      <div className="field">
        <span className="arena-settings-label" id="arena-deslocamento-y">
          Deslocar na vertical: {draft.deslocamentoYPx} px
        </span>
        <div className="arena-stepper" role="group" aria-labelledby="arena-deslocamento-y">
          <button
            type="button"
            className="btn btn-ghost"
            aria-label="Mover a grade para cima"
            onClick={() => update({ deslocamentoYPx: draft.deslocamentoYPx - 1 })}
          >
            ↑
          </button>
          <button
            type="button"
            className="btn btn-ghost"
            aria-label="Mover a grade para baixo"
            onClick={() => update({ deslocamentoYPx: draft.deslocamentoYPx + 1 })}
          >
            ↓
          </button>
        </div>
      </div>
      <div className="field">
        <label htmlFor="arena-metros">Metros por quadrado</label>
        <input
          id="arena-metros"
          type="text"
          inputMode="decimal"
          value={metros}
          onChange={(e) => {
            setMetros(e.target.value);
            const value = parseMeters(e.target.value);
            if (metersValid(value)) onChange({ ...draft, metrosPorQuadrado: value });
          }}
        />
      </div>
      <label className="arena-settings-check arena-settings-wide">
        <input
          type="checkbox"
          checked={draft.linhasVisiveis}
          onChange={(e) => update({ linhasVisiveis: e.target.checked })}
        />
        Mostrar as linhas da grade do Arcana
      </label>
      <p className="muted arena-settings-hint">
        Grade: {size.largura} × {size.altura} quadrados. Só você vê a prévia até aplicar; os tokens continuam no mesmo
        ponto do mapa.
      </p>
      <div className="arena-settings-actions">
        <button type="button" className="btn btn-ghost" onClick={onCancel}>
          Cancelar
        </button>
        <button type="submit" className="btn btn-primary" disabled={!metersOk || disabled}>
          Aplicar
        </button>
      </div>
    </form>
  );
}

export default function ArenaSettings({
  arena,
  draft,
  disabled,
  uploading,
  onDraftChange,
  onApplySize,
  onApplyCalibration,
  onUpload,
  onRemoveBackground,
  onCancel,
}: ArenaSettingsProps) {
  const fileRef = useRef<HTMLInputElement>(null);
  const [prepareNewMap, setPrepareNewMap] = useState(true);

  const chooseFile = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (file) onUpload(file, prepareNewMap);
  };

  return (
    <div className="arena-settings">
      <div className="arena-settings-background">
        <input ref={fileRef} type="file" accept="image/*" hidden onChange={chooseFile} />
        <button
          type="button"
          className="btn btn-ghost"
          disabled={disabled || uploading}
          onClick={() => fileRef.current?.click()}
        >
          {uploading ? 'Enviando imagem...' : arena.fundo ? '🖼 Trocar imagem de fundo' : '🖼 Enviar imagem de fundo'}
        </button>
        {arena.fundo && (
          <button
            type="button"
            className="btn btn-ghost arena-settings-remove"
            disabled={disabled || uploading}
            onClick={onRemoveBackground}
          >
            Remover imagem
          </button>
        )}
        <label className="arena-settings-check">
          <input
            type="checkbox"
            checked={prepareNewMap}
            disabled={disabled || uploading}
            onChange={(e) => setPrepareNewMap(e.target.checked)}
          />
          Preparar o mapa antes de mostrar aos jogadores
        </label>
        <span className="muted arena-settings-note">
          A imagem é reduzida para até {ARENA_BACKGROUND_MAX_SIDE} px antes do envio.
        </span>
      </div>
      {arena.fundo && draft ? (
        <CalibrationFields
          key={arena.fundo.atualizadoEm}
          arena={arena}
          draft={draft}
          disabled={disabled}
          onChange={onDraftChange}
          onApply={onApplyCalibration}
          onCancel={onCancel}
        />
      ) : (
        <SizeFields arena={arena} disabled={disabled} onApply={onApplySize} onCancel={onCancel} />
      )}
    </div>
  );
}
