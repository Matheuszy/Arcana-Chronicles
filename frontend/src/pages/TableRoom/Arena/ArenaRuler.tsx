import { CSSProperties } from 'react';
import { Cell } from './arenaGeometry';

interface ArenaRulerProps {
  from: Cell;
  to: Cell | null;
  color: string | null | undefined;
  label: string | null;
  cell: number;
  width: number;
  height: number;
}

const centerOf = (point: Cell, size: number) => ({ x: (point.x + 0.5) * size, y: (point.y + 0.5) * size });

export default function ArenaRuler({ from, to, color, label, cell, width, height }: ArenaRulerProps) {
  const start = centerOf(from, cell);
  const end = to ? centerOf(to, cell) : null;
  const radius = Math.max(4, cell * 0.14);
  const labelAt = to ?? from;
  const style = (color ? { '--ruler-color': color } : {}) as CSSProperties;

  return (
    <>
      <svg className="arena-ruler" width={width} height={height} style={style} aria-hidden="true">
        <circle cx={start.x} cy={start.y} r={radius} />
        {end && (
          <>
            <line x1={start.x} y1={start.y} x2={end.x} y2={end.y} />
            <circle cx={end.x} cy={end.y} r={radius} />
          </>
        )}
      </svg>
      {label && (
        <span
          className="arena-ruler-label"
          style={{ ...style, left: centerOf(labelAt, cell).x, top: labelAt.y * cell }}
          aria-hidden="true"
        >
          {label}
        </span>
      )}
    </>
  );
}
