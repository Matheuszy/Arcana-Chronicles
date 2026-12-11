import { CSSProperties, useMemo } from 'react';
import { Mask, maskImage } from './arenaMask';

interface ArenaEffectLayersProps {
  shadow: Mask;
  fog: Mask;
  width: number;
  height: number;
  isMaster: boolean;
}

const maskStyle = (url: string): CSSProperties => ({
  maskImage: `url(${url})`,
  WebkitMaskImage: `url(${url})`,
  maskSize: '100% 100%',
  WebkitMaskSize: '100% 100%',
});

export default function ArenaEffectLayers({ shadow, fog, width, height, isMaster }: ArenaEffectLayersProps) {
  const shadowUrl = useMemo(() => maskImage(shadow, width, height), [shadow, width, height]);
  const fogUrl = useMemo(() => maskImage(fog, width, height), [fog, width, height]);

  return (
    <>
      {shadowUrl && (
        <div
          className={`arena-shadow ${isMaster ? 'is-master' : ''}`}
          style={maskStyle(shadowUrl)}
          aria-hidden="true"
        />
      )}
      {fogUrl && (
        <div className="arena-fog" style={maskStyle(fogUrl)} aria-hidden="true">
          <span className="arena-fog-drift" />
          <span className="arena-fog-drift arena-fog-drift--slow" />
        </div>
      )}
    </>
  );
}
