import { CSSProperties, useMemo } from 'react';
import { Mask, maskImage } from './arenaMask';
import { EffectLayer } from './EffectsPanel';

interface ArenaEffectLayersProps {
  masks: Record<EffectLayer, Mask>;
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

const WEATHER_LAYERS: { layer: EffectLayer; className: string }[] = [
  { layer: 'CHUVA', className: 'arena-rain' },
  { layer: 'NEVE', className: 'arena-snow' },
  { layer: 'BRASAS', className: 'arena-embers' },
];

function useMaskImage(mask: Mask, width: number, height: number): string | null {
  return useMemo(() => maskImage(mask, width, height), [mask, width, height]);
}

export default function ArenaEffectLayers({ masks, width, height, isMaster }: ArenaEffectLayersProps) {
  const shadowUrl = useMaskImage(masks.SOMBRA, width, height);
  const fogUrl = useMaskImage(masks.NEVOA, width, height);
  const rainUrl = useMaskImage(masks.CHUVA, width, height);
  const snowUrl = useMaskImage(masks.NEVE, width, height);
  const embersUrl = useMaskImage(masks.BRASAS, width, height);
  const weatherUrls: Record<string, string | null> = { CHUVA: rainUrl, NEVE: snowUrl, BRASAS: embersUrl };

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
      {WEATHER_LAYERS.map(({ layer, className }) => {
        const url = weatherUrls[layer];
        if (!url) return null;
        return (
          <div key={layer} className={`arena-weather ${className}`} style={maskStyle(url)} aria-hidden="true">
            <span className="arena-weather-fall" />
            <span className="arena-weather-fall arena-weather-fall--far" />
          </div>
        );
      })}
    </>
  );
}
