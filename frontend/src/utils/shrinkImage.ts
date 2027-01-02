export interface ShrinkOptions {
  maxSide: number;
  maxBytes: number;
  background?: string;
}

export interface CropOptions {
  width: number;
  height: number;
  maxBytes: number;
}

const QUALITY_STEPS = [0.85, 0.7, 0.55];

const toBlob = (canvas: HTMLCanvasElement, type: string, quality: number) =>
  new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, type, quality));

async function loadBitmap(file: File): Promise<ImageBitmap> {
  if (!file.type.startsWith('image/')) {
    throw new Error('Escolha um arquivo de imagem.');
  }
  try {
    return await createImageBitmap(file);
  } catch {
    throw new Error('Não foi possível ler esta imagem. Tente uma em JPEG, PNG ou WebP.');
  }
}

function prepareCanvas(bitmap: ImageBitmap, width: number, height: number) {
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const context = canvas.getContext('2d');
  if (!context) {
    bitmap.close();
    throw new Error('Seu navegador não conseguiu preparar a imagem.');
  }
  return { canvas, context };
}

async function encodeWithinLimit(canvas: HTMLCanvasElement, maxBytes: number): Promise<Blob> {
  for (const quality of QUALITY_STEPS) {
    const webp = await toBlob(canvas, 'image/webp', quality);
    const image = webp?.type === 'image/webp' ? webp : await toBlob(canvas, 'image/jpeg', quality);
    if (image && image.size <= maxBytes) return image;
  }
  throw new Error('A imagem continuou grande demais mesmo reduzida. Tente outra.');
}

export async function shrinkImage(file: File, { maxSide, maxBytes, background }: ShrinkOptions): Promise<Blob> {
  const bitmap = await loadBitmap(file);
  const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
  const { canvas, context } = prepareCanvas(
    bitmap,
    Math.max(1, Math.round(bitmap.width * scale)),
    Math.max(1, Math.round(bitmap.height * scale)),
  );
  if (background) {
    context.fillStyle = background;
    context.fillRect(0, 0, canvas.width, canvas.height);
  }
  context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  return encodeWithinLimit(canvas, maxBytes);
}

export async function cropImage(file: File, { width, height, maxBytes }: CropOptions): Promise<Blob> {
  const bitmap = await loadBitmap(file);
  const targetRatio = width / height;
  const sourceRatio = bitmap.width / bitmap.height;
  const sourceWidth = sourceRatio > targetRatio ? bitmap.height * targetRatio : bitmap.width;
  const sourceHeight = sourceRatio > targetRatio ? bitmap.height : bitmap.width / targetRatio;
  const sourceX = (bitmap.width - sourceWidth) / 2;
  const sourceY = (bitmap.height - sourceHeight) / 2;
  const { canvas, context } = prepareCanvas(bitmap, width, height);
  context.imageSmoothingQuality = 'high';
  context.drawImage(bitmap, sourceX, sourceY, sourceWidth, sourceHeight, 0, 0, width, height);
  bitmap.close();
  return encodeWithinLimit(canvas, maxBytes);
}
