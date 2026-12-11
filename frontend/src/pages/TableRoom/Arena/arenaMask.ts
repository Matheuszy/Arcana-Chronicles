export type Mask = Uint8Array;

export function decodeMask(encoded: string | null | undefined, total: number): Mask {
  const mask = new Uint8Array(total);
  if (!encoded) return mask;
  let bytes: string;
  try {
    bytes = atob(encoded);
  } catch {
    return mask;
  }
  for (let byteIndex = 0; byteIndex < bytes.length; byteIndex++) {
    const value = bytes.charCodeAt(byteIndex);
    for (let bit = 0; bit < 8; bit++) {
      const index = byteIndex * 8 + bit;
      if (index < total && (value >> bit) & 1) mask[index] = 1;
    }
  }
  return mask;
}

export function encodeMask(mask: Mask): string {
  let last = mask.length - 1;
  while (last >= 0 && !mask[last]) last--;
  if (last < 0) return '';
  const bytes = new Uint8Array(Math.floor(last / 8) + 1);
  for (let index = 0; index <= last; index++) {
    if (mask[index]) bytes[index >> 3] |= 1 << (index & 7);
  }
  let text = '';
  bytes.forEach((value) => {
    text += String.fromCharCode(value);
  });
  return btoa(text);
}

export function countCells(mask: Mask): number {
  let count = 0;
  for (let index = 0; index < mask.length; index++) count += mask[index];
  return count;
}

export function coversArea(mask: Mask, width: number, x: number, y: number, side: number, every: boolean): boolean {
  for (let row = y; row < y + side; row++) {
    for (let column = x; column < x + side; column++) {
      const covered = column < width && mask[row * width + column] === 1;
      if (every && !covered) return false;
      if (!every && covered) return true;
    }
  }
  return every;
}

const MASK_PIXELS_PER_CELL = 4;

export function maskImage(mask: Mask, width: number, height: number): string | null {
  if (!mask.some((value) => value === 1)) return null;
  const canvas = document.createElement('canvas');
  canvas.width = width * MASK_PIXELS_PER_CELL;
  canvas.height = height * MASK_PIXELS_PER_CELL;
  const context = canvas.getContext('2d');
  if (!context) return null;
  context.fillStyle = '#fff';
  for (let index = 0; index < width * height; index++) {
    if (mask[index]) {
      context.fillRect(
        (index % width) * MASK_PIXELS_PER_CELL,
        Math.floor(index / width) * MASK_PIXELS_PER_CELL,
        MASK_PIXELS_PER_CELL,
        MASK_PIXELS_PER_CELL,
      );
    }
  }
  return canvas.toDataURL('image/png');
}

export interface MaskCell {
  x: number;
  y: number;
}

export function paintLine(
  mask: Mask,
  width: number,
  height: number,
  from: MaskCell,
  to: MaskCell,
  brush: number,
  value: 0 | 1,
): Mask {
  const painted = new Uint8Array(mask);
  const steps = Math.max(Math.abs(to.x - from.x), Math.abs(to.y - from.y));
  const reach = Math.floor(brush / 2);
  for (let step = 0; step <= steps; step++) {
    const progress = steps === 0 ? 0 : step / steps;
    const centerX = Math.round(from.x + (to.x - from.x) * progress);
    const centerY = Math.round(from.y + (to.y - from.y) * progress);
    for (let y = centerY - reach; y <= centerY + reach; y++) {
      for (let x = centerX - reach; x <= centerX + reach; x++) {
        if (x >= 0 && y >= 0 && x < width && y < height) painted[y * width + x] = value;
      }
    }
  }
  return painted;
}
